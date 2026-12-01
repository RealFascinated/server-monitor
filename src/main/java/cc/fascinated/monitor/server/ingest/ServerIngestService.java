package cc.fascinated.monitor.server.ingest;

import cc.fascinated.monitor.metrics.vm.write.MetricSink;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.ApplicationEventPublisher;
import cc.fascinated.monitor.server.event.ServerStatusChangedEvent;
import cc.fascinated.monitor.common.util.TransactionUtils;
import cc.fascinated.monitor.common.security.AuthUtils;
import cc.fascinated.monitor.common.exception.impl.BadRequestException;
import cc.fascinated.monitor.common.exception.impl.UnauthorizedException;
import cc.fascinated.monitor.metrics.platform.collector.PlatformMetricsRecorder;
import cc.fascinated.monitor.metrics.server.catalog.ServerSeriesRegistry;
import cc.fascinated.monitor.metrics.server.series.ServerStatusSeries;
import cc.fascinated.monitor.metrics.vm.write.MetricWriteContext;
import cc.fascinated.monitor.metrics.vm.VictoriaMetricsWriteClient;
import cc.fascinated.monitor.server.domain.ServerRepository;
import cc.fascinated.monitor.server.domain.ServerRow;
import cc.fascinated.monitor.server.domain.ServerStatus;
import cc.fascinated.monitor.server.incident.IncidentService;
import cc.fascinated.monitor.server.ingest.IngestBatchValidator.AcceptedSample;
import cc.fascinated.monitor.server.ingest.IngestBatchValidator.BatchPlan;
import cc.fascinated.monitor.server.ingest.payload.ServerDetails;
import cc.fascinated.monitor.server.domain.ServerInventoryRow;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import org.jspecify.annotations.Nullable;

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
    private final ObjectProvider<IngestMetricObserver> metricObserver;

    public ServerIngestService(ServerRepository serverRepository,
                               ServerIngestTokenRepository serverIngestTokenRepository,
                               PlatformMetricsRecorder platformMetricsRecorder,
                               VictoriaMetricsWriteClient victoriaMetricsWriteClient,
                               IncidentService incidentService,
                               IngestSampleChecker sampleChecker,
                               IngestBatchValidator batchValidator,
                               BackfillLimiter backfillLimiter,
                               ApplicationEventPublisher eventPublisher,
                               ObjectProvider<IngestMetricObserver> metricObserver) {
        this.serverRepository = serverRepository;
        this.serverIngestTokenRepository = serverIngestTokenRepository;
        this.platformMetricsRecorder = platformMetricsRecorder;
        this.victoriaMetricsWriteClient = victoriaMetricsWriteClient;
        this.incidentService = incidentService;
        this.sampleChecker = sampleChecker;
        this.batchValidator = batchValidator;
        this.backfillLimiter = backfillLimiter;
        this.eventPublisher = eventPublisher;
        this.metricObserver = metricObserver;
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
        ServerSeriesRegistry.write(ctx, metrics);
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
                    ServerSeriesRegistry.write(
                            new MetricWriteContext(buffer, server.getId(), sample.timestamp().getEpochSecond()),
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

    /** The observer's sink for this server, or null when no observer is registered or it has nothing to watch. */
    private @Nullable MetricSink observerSink(long serverId, long timestampSeconds) {
        IngestMetricObserver observer = this.metricObserver.getIfAvailable();
        return observer == null ? null : observer.sinkFor(serverId, timestampSeconds);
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
