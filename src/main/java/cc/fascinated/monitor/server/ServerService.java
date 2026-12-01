package cc.fascinated.monitor.server;

import org.springframework.context.ApplicationEventPublisher;
import cc.fascinated.monitor.server.event.ServerStatusChangedEvent;
import cc.fascinated.monitor.common.util.TransactionUtils;
import cc.fascinated.monitor.common.client.InternetConnectivityService;
import cc.fascinated.monitor.common.exception.impl.NotFoundException;
import cc.fascinated.monitor.common.util.NumberUtils;
import cc.fascinated.monitor.common.web.Pagination;
import cc.fascinated.monitor.common.client.MonitorServerProperties;
import cc.fascinated.monitor.metrics.server.series.DiskSeries;
import cc.fascinated.monitor.metrics.server.series.HostSeries;
import cc.fascinated.monitor.metrics.server.model.VmGaugeSeries;
import cc.fascinated.monitor.metrics.shared.domain.MetricQueryWindow;
import cc.fascinated.monitor.metrics.shared.response.ServerMetricsResponse;
import cc.fascinated.monitor.metrics.vm.VictoriaMetricsWriteClient;
import cc.fascinated.monitor.metrics.vm.VmMetricsReader;
import cc.fascinated.monitor.server.access.ServerAccessListResponse;
import cc.fascinated.monitor.server.access.ServerAccessService;
import cc.fascinated.monitor.server.access.ServerInviteCreatedResponse;
import cc.fascinated.monitor.server.access.ServerMemberInviteRequest;
import cc.fascinated.monitor.server.access.ServerPermission;
import cc.fascinated.monitor.server.access.ServerRole;
import cc.fascinated.monitor.server.folder.ServerFolderAssignmentResponse;
import cc.fascinated.monitor.server.folder.ServerFolderService;
import cc.fascinated.monitor.server.folder.UpdateServerFolderRequest;
import cc.fascinated.monitor.server.incident.IncidentResponse;
import cc.fascinated.monitor.server.incident.IncidentService;
import cc.fascinated.monitor.server.ingest.IngestTokenResponse;
import cc.fascinated.monitor.server.ingest.ServerIngestService;
import cc.fascinated.monitor.server.inventory.ServerCpuSnapshot;
import cc.fascinated.monitor.server.inventory.ServerDiskSnapshot;
import cc.fascinated.monitor.server.inventory.ServerMemorySnapshot;
import cc.fascinated.monitor.user.UserRow;
import lombok.extern.slf4j.Slf4j;
import org.jetbrains.annotations.Nullable;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/** Server operations: listing, creating, renaming and deleting servers, access checks and the stale-server sweep. */
@Service
@Slf4j
public class ServerService {
    private final ServerRepository serverRepository;
    private final VictoriaMetricsWriteClient victoriaMetricsWriteClient;
    private final VmMetricsReader vmMetricsReader;
    private final ServerAccessService serverAccessService;
    private final MonitorServerProperties serverProperties;
    private final InternetConnectivityService internetConnectivityService;
    private final ServerFolderService serverFolderService;
    private final IncidentService incidentService;
    private final ServerIngestService serverIngestService;
    private final ApplicationEventPublisher eventPublisher;
    private final Instant startedAt = Instant.now();

    public ServerService(ServerRepository serverRepository,
                         VictoriaMetricsWriteClient victoriaMetricsWriteClient,
                         VmMetricsReader vmMetricsReader,
                         ServerAccessService serverAccessService,
                         MonitorServerProperties serverProperties,
                         InternetConnectivityService internetConnectivityService,
                         ServerFolderService serverFolderService,
                         IncidentService incidentService,
                         ServerIngestService serverIngestService,
                         ApplicationEventPublisher eventPublisher) {
        this.serverRepository = serverRepository;
        this.victoriaMetricsWriteClient = victoriaMetricsWriteClient;
        this.vmMetricsReader = vmMetricsReader;
        this.serverAccessService = serverAccessService;
        this.serverProperties = serverProperties;
        this.internetConnectivityService = internetConnectivityService;
        this.serverFolderService = serverFolderService;
        this.incidentService = incidentService;
        this.serverIngestService = serverIngestService;
        this.eventPublisher = eventPublisher;
    }

    /**
     * Sweeps servers whose heartbeat is too old, marking them offline and opening incidents; it waits out a startup grace period and does nothing when the internet probe fails.
     */
    @Scheduled(fixedDelayString = "${monitor.metrics.refresh-interval}")
    @Transactional
    public void markStaleServersOffline() {
        // Heartbeats can't have been recorded while the backend was down, so right after a start every server looks
        // stale. Give agents a full offline threshold to check back in before judging them.
        if (Instant.now().isBefore(this.startedAt.plus(this.serverProperties.getOfflineThreshold()))) {
            return;
        }
        if (!this.internetConnectivityService.isAvailable()) {
            log.info("Skipping stale-server offline check, internet connectivity probe failed");
            return;
        }
        Instant cutoff = Instant.now().minus(this.serverProperties.getOfflineThreshold());
        List<ServerRow> staleServers = this.serverRepository.findStaleServers(cutoff, ServerStatus.ONLINE);
        if (staleServers.isEmpty()) {
            return;
        }
        // Update one server at a time so only the servers this pass actually flipped get an incident. A single
        // bulk update would also count servers that checked back in between the stale query and the update.
        List<ServerRow> flippedServers = new ArrayList<>();
        for (ServerRow server : staleServers) {
            int updated = this.serverRepository.markServerOfflineIfStale(
                    server.getId(), cutoff, ServerStatus.OFFLINE, ServerStatus.ONLINE);
            if (updated == 1) {
                flippedServers.add(server);
            }
        }
        if (flippedServers.isEmpty()) {
            return;
        }
        log.info("Marked {} server(s) offline (no update since {})", flippedServers.size(), cutoff);
        for (ServerRow server : flippedServers) {
            this.incidentService.openOutage(server.getId(), server.getLastHeartbeat());
            long serverId = server.getId();
            // after commit, and only if no heartbeat brought the server back in the meantime
            TransactionUtils.afterCommit(() -> {
                if (this.serverRepository.findStatusById(serverId).orElse(null) == ServerStatus.OFFLINE) {
                    this.eventPublisher.publishEvent(new ServerStatusChangedEvent(serverId, false));
                }
            });
        }
        this.serverIngestService.writeServerStatusOffline(flippedServers.stream().map(ServerRow::getId).toList());
    }

    /** Every server the caller can see, in name order. */
    public List<ServerResponse> listServers(UserRow user) {
        List<ServerRow> servers = listAccessibleServers(user);
        if (servers.isEmpty()) {
            return List.of();
        }
        ServerResponseContext context = fetchServerResponseContext(servers, user.getId());
        Map<Long, ServerRole> rolesByServerId = this.serverAccessService.findRolesByUserId(user.getId());
        return servers.stream()
                .map(server -> toServerResponse(server, rolesByServerId.get(server.getId()), context))
                .toList();
    }

    /** The caller's servers whose name contains {@code nameContains} (ignoring case); a blank filter keeps all. */
    public List<ServerResponse> listServers(UserRow user, @Nullable String nameContains) {
        List<ServerResponse> servers = listServers(user);
        if (nameContains == null || nameContains.isBlank()) {
            return servers;
        }
        String needle = nameContains.trim().toLowerCase(Locale.ROOT);
        return servers.stream()
                .filter(server -> server.serverName().toLowerCase(Locale.ROOT).contains(needle))
                .toList();
    }

    /** One server as the caller sees it. */
    public ServerResponse getServer(UserRow user, long serverId) {
        ServerRow server = requireServer(user, serverId, ServerPermission.VIEW_SERVER);
        ServerRole role = requireRole(user, server);
        ServerResponseContext context = fetchServerResponseContext(List.of(server), user.getId());
        return toServerResponse(server, role, context);
    }

    /** Status summary of one server, for the UI's status polls. */
    public ServerStatusResponse getServerStatus(UserRow user, long serverId) {
        ServerRow server = requireServer(user, serverId, ServerPermission.VIEW_SERVER);
        return ServerStatusResponse.from(server);
    }

    /** One page of the server's incidents, after checking the caller may view the server. */
    public Pagination.Page<IncidentResponse> listIncidents(UserRow user, long serverId, int page, int count) {
        requireServer(user, serverId, ServerPermission.VIEW_SERVER);
        return this.incidentService.listIncidents(serverId, page, count);
    }

    /** Moves a server into a folder on the caller's behalf. */
    @Transactional
    public ServerFolderAssignmentResponse updateServerFolder(
            UserRow user,
            long serverId,
            UpdateServerFolderRequest request
    ) {
        ServerRow server = requireServer(user, serverId, ServerPermission.ASSIGN_FOLDER);
        String folderName = this.serverFolderService.updateServerFolder(user, server, request.folderName());
        return new ServerFolderAssignmentResponse(serverId, folderName);
    }

    /** The dashboard metrics for one server over the requested window. */
    public ServerMetricsResponse getServerMetrics(UserRow user, long serverId, MetricQueryWindow window) {
        ServerRow server = requireServer(user, serverId, ServerPermission.VIEW_METRICS);
        return this.vmMetricsReader.readDashboard(server.getId(), window);
    }

    /** Members and pending invites of a server. */
    public ServerAccessListResponse listMembers(UserRow user, long serverId) {
        return this.serverAccessService.listAccess(user, this.serverRepository.findByIdOrThrow(serverId));
    }

    /** Invites a user to the server. */
    public ServerInviteCreatedResponse inviteMember(UserRow user, long serverId, ServerMemberInviteRequest request) {
        return this.serverAccessService.inviteUser(user, this.serverRepository.findByIdOrThrow(serverId), request);
    }

    /** Removes a member from the server. */
    public void removeMember(UserRow user, long serverId, long memberUserId) {
        this.serverAccessService.removeMember(user, this.serverRepository.findByIdOrThrow(serverId), memberUserId);
    }

    /** Removes the caller from the server. */
    public void leaveServer(UserRow user, long serverId) {
        this.serverAccessService.leaveServer(user, this.serverRepository.findByIdOrThrow(serverId));
    }

    /** Revokes a pending invite. */
    public void revokeInvite(UserRow user, long serverId, long inviteId) {
        this.serverAccessService.revokeInvite(user, this.serverRepository.findByIdOrThrow(serverId), inviteId);
    }

    /** Creates a server owned by the caller, optionally in a folder, and issues its first ingest token. */
    @Transactional
    public CreatedServerResponse createServer(UserRow user, ServerCreateRequest createRequest) {
        Instant now = Instant.now();
        ServerRow serverRow = this.serverRepository.save(new ServerRow(createRequest.name(), now));
        this.serverAccessService.addOwner(serverRow.getId(), user.getId(), now);
        UUID ingestToken = this.serverIngestService.issueIngestToken(serverRow.getId());

        String folderName = createRequest.folderName();
        if (folderName != null && !folderName.isBlank()) {
            this.serverFolderService.updateServerFolder(user, serverRow, folderName.trim());
        }

        return new CreatedServerResponse(
                serverRow.getServerName(),
                serverRow.getId(),
                ingestToken
        );
    }

    /** Loads a server and checks the caller holds the given permission. */
    public ServerRow requireServer(UserRow user, long serverId, ServerPermission permission) {
        ServerRow server = this.serverRepository.findByIdOrThrow(serverId);
        this.serverAccessService.requirePermission(user, server, permission);
        return server;
    }

    /** Renames a server and returns it as the caller sees it. */
    @Transactional
    public ServerResponse renameServer(UserRow user, long serverId, ServerRenameRequest request) {
        ServerRow server = requireServer(user, serverId, ServerPermission.RENAME_SERVER);
        server.setServerName(request.name());
        this.serverRepository.save(server);
        ServerRole role = requireRole(user, server);
        ServerResponseContext context = fetchServerResponseContext(List.of(server), user.getId());
        return toServerResponse(server, role, context);
    }

    /** Deletes a server and its stored series in VictoriaMetrics. */
    @Transactional
    public void deleteServer(UserRow user, long serverId) {
        requireServer(user, serverId, ServerPermission.DELETE_SERVER);
        this.victoriaMetricsWriteClient.deleteSeriesForServer(serverId);
        this.serverRepository.deleteById(serverId);
        log.info("Deleted server {} and its VictoriaMetrics series", serverId);
    }

    /** Issues a new ingest token for a server. */
    @Transactional
    public IngestTokenResponse rotateIngestToken(UserRow user, long serverId) {
        requireServer(user, serverId, ServerPermission.ROTATE_INGEST_TOKEN);
        UUID ingestToken = this.serverIngestService.rotateIngestToken(serverId);
        return new IngestTokenResponse(serverId, ingestToken);
    }

    private List<ServerRow> listAccessibleServers(UserRow user) {
        List<Long> serverIds = this.serverAccessService.findAccessibleServerIds(user.getId());
        if (serverIds.isEmpty()) {
            return List.of();
        }
        List<ServerRow> servers = new ArrayList<>(this.serverRepository.findAllById(serverIds));
        servers.sort(ServerUtils.NAME_ORDER);
        return servers;
    }

    /** The caller's role on a server they just passed a permission check for. */
    private ServerRole requireRole(UserRow user, ServerRow server) {
        return this.serverAccessService.findRole(server.getId(), user.getId())
                .orElseThrow(() -> new NotFoundException(
                        "No access for user \"%s\" on server \"%s\"".formatted(user.getId(), server.getId())));
    }

    private static final String ROOT_DISK_MOUNT = "/";
    private static final Map<String, String> ROOT_DISK_LABEL = Map.of("disk", ROOT_DISK_MOUNT);

    private ServerResponseContext fetchServerResponseContext(List<ServerRow> servers, long userId) {
        List<Long> serverIds = servers.stream().map(ServerRow::getId).toList();
        List<Long> onlineServerIds = servers.stream()
                .filter(server -> server.getStatus() == ServerStatus.ONLINE)
                .map(ServerRow::getId)
                .toList();
        return new ServerResponseContext(
                fetchLatestHostMetrics(onlineServerIds),
                this.vmMetricsReader.fetchUptimePercent30d(serverIds),
                this.serverFolderService.findFolderNamesByServerIds(userId, serverIds)
        );
    }

    private ServerResponse toServerResponse(ServerRow server, ServerRole role, ServerResponseContext context) {
        Double uptime = context.uptimePercent30d().get(server.getId());
        String folderName = context.folderNamesByServerId().get(server.getId());
        if (server.getStatus() != ServerStatus.ONLINE) {
            return ServerResponse.from(server, role, null, null, null, uptime, folderName);
        }
        long serverId = server.getId();
        LatestHostMetrics metrics = context.hostMetrics();
        return ServerResponse.from(
                server,
                role,
                new ServerCpuSnapshot(
                        metrics.cpuUsage().get(serverId),
                        metrics.cpuUser().get(serverId),
                        metrics.cpuSystem().get(serverId),
                        metrics.cpuIowait().get(serverId),
                        metrics.cpuSteal().get(serverId)
                ),
                new ServerMemorySnapshot(
                        NumberUtils.toLong(metrics.memUsage().get(serverId)),
                        NumberUtils.toLong(metrics.memMax().get(serverId))
                ),
                new ServerDiskSnapshot(
                        NumberUtils.toLong(metrics.diskUsage().get(serverId)),
                        NumberUtils.toLong(metrics.diskMax().get(serverId))
                ),
                uptime,
                folderName
        );
    }

    private LatestHostMetrics fetchLatestHostMetrics(List<Long> serverIds) {
        if (serverIds.isEmpty()) {
            return LatestHostMetrics.empty();
        }
        Map<VmGaugeSeries, Map<Long, Double>> latest =
                this.vmMetricsReader.fetchLatestMetrics(
                        List.of(
                                HostSeries.CPU_USAGE,
                                HostSeries.CPU_USER_PCT,
                                HostSeries.CPU_SYSTEM_PCT,
                                HostSeries.CPU_IOWAIT_PCT,
                                HostSeries.CPU_STEAL_PCT,
                                HostSeries.MEM_USAGE,
                                HostSeries.MEM_TOTAL,
                                DiskSeries.USED_BYTES,
                                DiskSeries.TOTAL_BYTES
                        ),
                        serverIds,
                        Map.of(
                                DiskSeries.USED_BYTES, ROOT_DISK_LABEL,
                                DiskSeries.TOTAL_BYTES, ROOT_DISK_LABEL
                        )
                );
        return new LatestHostMetrics(
                latest.getOrDefault(HostSeries.CPU_USAGE, Map.of()),
                latest.getOrDefault(HostSeries.CPU_USER_PCT, Map.of()),
                latest.getOrDefault(HostSeries.CPU_SYSTEM_PCT, Map.of()),
                latest.getOrDefault(HostSeries.CPU_IOWAIT_PCT, Map.of()),
                latest.getOrDefault(HostSeries.CPU_STEAL_PCT, Map.of()),
                latest.getOrDefault(HostSeries.MEM_USAGE, Map.of()),
                latest.getOrDefault(HostSeries.MEM_TOTAL, Map.of()),
                latest.getOrDefault(DiskSeries.USED_BYTES, Map.of()),
                latest.getOrDefault(DiskSeries.TOTAL_BYTES, Map.of())
        );
    }

    private record ServerResponseContext(
            LatestHostMetrics hostMetrics,
            Map<Long, Double> uptimePercent30d,
            Map<Long, String> folderNamesByServerId
    ) {}

    private record LatestHostMetrics(
            Map<Long, Double> cpuUsage,
            Map<Long, Double> cpuUser,
            Map<Long, Double> cpuSystem,
            Map<Long, Double> cpuIowait,
            Map<Long, Double> cpuSteal,
            Map<Long, Double> memUsage,
            Map<Long, Double> memMax,
            Map<Long, Double> diskUsage,
            Map<Long, Double> diskMax
    ) {
        private static LatestHostMetrics empty() {
            return new LatestHostMetrics(
                    Map.of(),
                    Map.of(),
                    Map.of(),
                    Map.of(),
                    Map.of(),
                    Map.of(),
                    Map.of(),
                    Map.of(),
                    Map.of()
            );
        }
    }
}
