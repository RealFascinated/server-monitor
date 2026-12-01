package cc.fascinated.monitor.server.ingest;

import cc.fascinated.monitor.metrics.vm.write.MetricSink;
import org.springframework.context.ApplicationEventPublisher;
import cc.fascinated.monitor.server.event.ServerStatusChangedEvent;
import cc.fascinated.monitor.common.util.TransactionUtils;
import cc.fascinated.monitor.common.security.AuthUtils;
import cc.fascinated.monitor.common.exception.impl.BadRequestException;
import cc.fascinated.monitor.common.exception.impl.UnauthorizedException;
import cc.fascinated.monitor.common.util.Utils;
import cc.fascinated.monitor.metrics.platform.collector.PlatformMetricsRecorder;
import cc.fascinated.monitor.metrics.server.series.AgentSeries;
import cc.fascinated.monitor.metrics.server.series.CpuCoreSeries;
import cc.fascinated.monitor.metrics.server.series.DiskSeries;
import cc.fascinated.monitor.metrics.server.series.DockerSeries;
import cc.fascinated.monitor.metrics.server.series.GpuSeries;
import cc.fascinated.monitor.metrics.server.series.HostSeries;
import cc.fascinated.monitor.metrics.server.series.MdArraySeries;
import cc.fascinated.monitor.metrics.server.series.NetworkSeries;
import cc.fascinated.monitor.metrics.server.series.PsiSeries;
import cc.fascinated.monitor.metrics.server.series.ServerStatusSeries;
import cc.fascinated.monitor.metrics.server.series.SmartSeries;
import cc.fascinated.monitor.metrics.server.series.TcpConnectionSeries;
import cc.fascinated.monitor.metrics.server.series.TemperatureSeries;
import cc.fascinated.monitor.metrics.server.series.ZfsArcSeries;
import cc.fascinated.monitor.metrics.server.series.ZfsPoolSeries;
import cc.fascinated.monitor.metrics.vm.write.MetricWriteContext;
import cc.fascinated.monitor.metrics.vm.VictoriaMetricsWriteClient;
import cc.fascinated.monitor.server.ServerRepository;
import cc.fascinated.monitor.server.ServerRow;
import cc.fascinated.monitor.server.ServerStatus;
import cc.fascinated.monitor.server.incident.IncidentService;
import cc.fascinated.monitor.server.ingest.IngestBatchValidator.AcceptedSample;
import cc.fascinated.monitor.server.ingest.IngestBatchValidator.BatchPlan;
import cc.fascinated.monitor.agent.payload.ServerDetails;
import cc.fascinated.monitor.agent.payload.ServerMetrics;
import cc.fascinated.monitor.server.inventory.ServerInventoryRow;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Accepts agent traffic: authenticating ingest tokens, recording heartbeats, writing samples to VictoriaMetrics and issuing tokens.
 */
@Service
@Slf4j
public class ServerIngestService {
    private final ServerRepository serverRepository;
    private final ServerIngestTokenRepository serverIngestTokenRepository;
    private final PlatformMetricsRecorder platformMetricsRecorder;
    private final VictoriaMetricsWriteClient victoriaMetricsWriteClient;
    private final IncidentService incidentService;
    private final IngestSampleChecker sampleChecker;
    private final IngestBatchValidator batchValidator;
    private final BackfillLimiter backfillLimiter;
    private final ApplicationEventPublisher eventPublisher;
    private final List<IngestMetricObserver> metricObservers;

    public ServerIngestService(ServerRepository serverRepository,
                               ServerIngestTokenRepository serverIngestTokenRepository,
                               PlatformMetricsRecorder platformMetricsRecorder,
                               VictoriaMetricsWriteClient victoriaMetricsWriteClient,
                               IncidentService incidentService,
                               IngestSampleChecker sampleChecker,
                               IngestBatchValidator batchValidator,
                               BackfillLimiter backfillLimiter,
                               ApplicationEventPublisher eventPublisher,
                               List<IngestMetricObserver> metricObservers) {
        this.serverRepository = serverRepository;
        this.serverIngestTokenRepository = serverIngestTokenRepository;
        this.platformMetricsRecorder = platformMetricsRecorder;
        this.victoriaMetricsWriteClient = victoriaMetricsWriteClient;
        this.incidentService = incidentService;
        this.sampleChecker = sampleChecker;
        this.batchValidator = batchValidator;
        this.backfillLimiter = backfillLimiter;
        this.eventPublisher = eventPublisher;
        this.metricObservers = metricObservers;
    }

    /**
     * Resolves the server behind a bearer ingest token, counting the attempt as an auth failure when it does not match.
     */
    public ServerRow authenticateIngestRequest(String authorizationHeader) {
        try {
            UUID token = AuthUtils.parseBearerToken(authorizationHeader);
            IngestTokenRow tokenRow = this.serverIngestTokenRepository.findByTokenHash(AuthUtils.hash(token.toString()))
                    .orElseThrow(() -> new UnauthorizedException("Invalid ingest token"));
            return this.serverRepository.findByIdOrThrow(tokenRow.getServerId());
        } catch (UnauthorizedException ex) {
            this.platformMetricsRecorder.recordIngestAuthFailure();
            throw ex;
        }
    }

    /** Marks the server online at the current moment. */
    @Transactional
    public void recordHeartbeat(ServerRow server) {
        markOnline(server, Instant.now());
    }

    /** Validates one sample, writes its gauges, then updates the server's stored inventory and timestamps. */
    @Transactional
    public void ingestMetrics(ServerRow server, IngestServerMetrics metrics, long payloadBytes) {
        long startedNanos = System.nanoTime();

        Instant now = Instant.now();

        String rejection = this.sampleChecker.rejectReason(metrics);
        if (rejection != null) {
            this.platformMetricsRecorder.recordRejectedSamples(rejection, 1);
            throw new BadRequestException("ingest payload rejected: " + rejection);
        }

        applyLatestSample(server, metrics, now);

        StringBuilder buffer = new StringBuilder();
        MetricWriteContext ctx = new MetricWriteContext(buffer, server.getId(), now.getEpochSecond(),
                observerSink(server.getId(), now.getEpochSecond()));
        writeSeries(ctx, metrics);
        ServerStatusSeries.writeOnline(ctx);
        this.victoriaMetricsWriteClient.flush(buffer.toString());

        markOnline(server, now);

        this.platformMetricsRecorder.recordIngest((System.nanoTime() - startedNanos) / 1_000_000_000.0, payloadBytes);
    }

    /**
     * Writes samples the agent buffered while it could not reach us. Samples keep their own
     * (skew-corrected) timestamps. They never touch status, heartbeat or incidents: the live push
     * path owns those, and a backlog must not make a server look newly online.
     */
    @Transactional
    public IngestBatchResponse ingestBatch(ServerRow server, IngestBatchRequest batch, long payloadBytes) {
        long startedNanos = System.nanoTime();
        Instant now = Instant.now();

        BatchPlan plan = this.batchValidator.plan(batch, now);
        this.backfillLimiter.acquire(server.getId(), plan.accepted().size());
        try {
            plan.skipped().forEach(this.platformMetricsRecorder::recordRejectedSamples);

            List<AcceptedSample> accepted = plan.accepted();
            if (!accepted.isEmpty()) {
                StringBuilder buffer = new StringBuilder();
                for (AcceptedSample sample : accepted) {
                    writeSeries(new MetricWriteContext(buffer, server.getId(), sample.timestamp().getEpochSecond()),
                            sample.metrics());
                }
                this.victoriaMetricsWriteClient.flush(buffer.toString());

                AcceptedSample newest = accepted.getLast();
                if (server.getLastUpdated() == null || newest.timestamp().isAfter(server.getLastUpdated())) {
                    applyLatestSample(server, newest.metrics(), newest.timestamp());
                    this.serverRepository.save(server);
                }
                this.platformMetricsRecorder.recordBackfilledSamples(accepted.size());
            }

            this.platformMetricsRecorder.recordIngest((System.nanoTime() - startedNanos) / 1_000_000_000.0, payloadBytes);
            return new IngestBatchResponse(accepted.size(), plan.skipped());
        } finally {
            this.backfillLimiter.release(server.getId());
        }
    }

    private void applyLatestSample(ServerRow server, IngestServerMetrics metrics, Instant sampledAt) {
        server.setAgentVersion(metrics.agentVersion().trim());

        ServerDetails serverDetails = metrics.serverDetails();
        ServerInventoryRow inventory = getOrCreateInventory(server);
        inventory.setIp(serverDetails.ip());
        inventory.setCoreCount(serverDetails.coreCount());
        inventory.setThreadCount(serverDetails.threadCount());
        inventory.setOsName(serverDetails.osName());
        inventory.setOsVersion(serverDetails.osVersion());
        inventory.setKernelVersion(serverDetails.kernelVersion());
        inventory.setCpuModel(serverDetails.cpuModel());
        inventory.setSocketCount(serverDetails.socketCount());
        server.setLastUptimeSeconds(serverDetails.uptimeSeconds());
        server.setLastUpdated(sampledAt);
    }

    private static void writeSeries(MetricWriteContext ctx, IngestServerMetrics metrics) {
        ServerMetrics serverMetrics = metrics.serverMetrics();
        HostSeries.write(ctx, serverMetrics, metrics.serverDetails());
        Utils.forEach(serverMetrics.cpuCoreMetrics(), core -> CpuCoreSeries.write(ctx, core));
        Utils.forEach(serverMetrics.temperatureMetrics(), reading -> TemperatureSeries.write(ctx, reading));
        Utils.forEach(metrics.interfaceMetrics(), iface -> NetworkSeries.write(ctx, iface));
        Utils.forEach(metrics.diskMetrics(), disk -> DiskSeries.write(ctx, disk));
        Utils.forEach(metrics.gpuMetrics(), gpu -> GpuSeries.write(ctx, gpu));
        if (metrics.zfsArcMetrics() != null) {
            ZfsArcSeries.write(ctx, metrics.zfsArcMetrics());
        }
        if (metrics.psiMetrics() != null) {
            PsiSeries.write(ctx, metrics.psiMetrics());
        }
        Utils.forEach(metrics.zfsPoolMetrics(), pool -> ZfsPoolSeries.write(ctx, pool));
        Utils.forEach(metrics.mdArrayMetrics(), array -> MdArraySeries.write(ctx, array));
        Utils.forEach(metrics.dockerContainers(), container -> DockerSeries.write(ctx, container));
        Utils.forEach(metrics.tcpConnectionMetrics(), tcp -> TcpConnectionSeries.write(ctx, tcp));
        Utils.forEach(metrics.smartMetrics(), disk -> SmartSeries.write(ctx, disk));
        if (metrics.agentMetrics() != null) {
            AgentSeries.write(ctx, metrics.agentMetrics());
        }
    }

    /** Writes a down status series for each server in one flush, used when several servers go offline together. */
    public void writeServerStatusOffline(List<Long> serverIds) {
        StringBuilder buffer = new StringBuilder();
        long epochSeconds = Instant.now().getEpochSecond();
        for (Long serverId : serverIds) {
            ServerStatusSeries.writeOffline(new MetricWriteContext(buffer, serverId, epochSeconds));
        }
        this.victoriaMetricsWriteClient.flush(buffer.toString());
    }

    /** Creates and stores a new ingest token for the server, returning the raw token once. */
    @Transactional
    public UUID issueIngestToken(long serverId) {
        UUID ingestToken = UUID.randomUUID();
        this.serverIngestTokenRepository.save(new IngestTokenRow(AuthUtils.hash(ingestToken.toString()), serverId));
        return ingestToken;
    }

    /** Replaces the server's stored token hash and returns the new raw token. */
    @Transactional
    public UUID rotateIngestToken(long serverId) {
        UUID ingestToken = UUID.randomUUID();
        String tokenHash = AuthUtils.hash(ingestToken.toString());
        IngestTokenRow row = this.serverIngestTokenRepository.findByServerId(serverId)
                .map(existing -> {
                    existing.setTokenHash(tokenHash);
                    return existing;
                })
                .orElseGet(() -> new IngestTokenRow(tokenHash, serverId));
        this.serverIngestTokenRepository.save(row);
        log.info("Rotated ingest token for server {}", serverId);
        return ingestToken;
    }

    /**
     * Records a heartbeat and closes any open outage. The row may have been loaded outside this
     * transaction, so its in-memory status can be stale; resolving unconditionally is safe because
     * with no open incident it is a cheap indexed no-op.
     */
    private void markOnline(ServerRow server, Instant now) {
        server.setLastHeartbeat(now);
        server.setStatus(ServerStatus.ONLINE);
        this.serverRepository.save(server);
        this.incidentService.resolveOpenOutage(server.getId(), now);
        long serverId = server.getId();
        // after commit, so alerts never act on an online flip that rolls back
        TransactionUtils.afterCommit(() -> this.eventPublisher.publishEvent(new ServerStatusChangedEvent(serverId, true)));
    }

    /** Combines the sinks of every observer interested in this server, or null when none are. */
    private MetricSink observerSink(long serverId, long timestampSeconds) {
        List<MetricSink> sinks = this.metricObservers.stream()
                .map(observer -> observer.sinkFor(serverId, timestampSeconds))
                .filter(java.util.Objects::nonNull)
                .toList();
        if (sinks.isEmpty()) {
            return null;
        }
        return (metricName, value, labels) -> {
            for (MetricSink sink : sinks) {
                sink.accept(metricName, value, labels);
            }
        };
    }

    private static ServerInventoryRow getOrCreateInventory(ServerRow server) {
        ServerInventoryRow inventory = server.getInventory();
        if (inventory == null) {
            inventory = new ServerInventoryRow(server);
            server.setInventory(inventory);
        }
        return inventory;
    }
}
