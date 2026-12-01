package cc.fascinated.monitor.server.ingest;

import cc.fascinated.monitor.server.ingest.payload.AgentMetrics;
import cc.fascinated.monitor.server.ingest.payload.DiskMetric;
import cc.fascinated.monitor.server.ingest.payload.DockerContainerMetric;
import cc.fascinated.monitor.server.ingest.payload.GpuMetric;
import cc.fascinated.monitor.server.ingest.payload.InterfaceMetrics;
import cc.fascinated.monitor.server.ingest.payload.MdArrayMetric;
import cc.fascinated.monitor.server.ingest.payload.PsiMetrics;
import cc.fascinated.monitor.server.ingest.payload.ServerDetails;
import cc.fascinated.monitor.server.ingest.payload.ServerMetrics;
import cc.fascinated.monitor.server.ingest.payload.SmartMetric;
import cc.fascinated.monitor.server.ingest.payload.TcpConnectionMetric;
import cc.fascinated.monitor.server.ingest.payload.ZfsArcMetrics;
import cc.fascinated.monitor.server.ingest.payload.ZfsPoolMetric;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** One agent report: version, server inventory, host metrics and every optional per-device list. */
public record IngestServerMetrics(
        String agentVersion,
        @Nullable Long timestamp,
        ServerDetails serverDetails,
        ServerMetrics serverMetrics,
        List<InterfaceMetrics> interfaceMetrics,
        List<DiskMetric> diskMetrics,
        @Nullable List<GpuMetric> gpuMetrics,
        @Nullable List<ZfsPoolMetric> zfsPoolMetrics,
        @Nullable List<MdArrayMetric> mdArrayMetrics,
        @Nullable ZfsArcMetrics zfsArcMetrics,
        @Nullable PsiMetrics psiMetrics,
        @Nullable List<DockerContainerMetric> dockerContainers,
        @Nullable List<TcpConnectionMetric> tcpConnectionMetrics,
        @Nullable AgentMetrics agentMetrics,
        @Nullable List<SmartMetric> smartMetrics
) {}
