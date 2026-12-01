package cc.fascinated.monitor.metrics.server.model;

import lombok.Getter;
import lombok.experimental.Accessors;

/** A family of gauges a server reports, plus the labels that identify one series inside it. */
@Getter
@Accessors(fluent = true)
public enum MetricFamily {
    HOST(MetricSection.HOST, new String[0]),
    PSI(MetricSection.PSI, new String[0]),
    CPU_CORE(MetricSection.CPU_CORES, new String[]{"cpu"}),
    DISK(MetricSection.DISKS, new String[]{"disk"}),
    NETWORK(MetricSection.NETWORKS, new String[]{"interface"}),
    GPU(MetricSection.GPUS, new String[]{"device_id", "gpu", "vendor"}, new String[]{"device_id"}),
    DOCKER(MetricSection.CONTAINERS, new String[]{"container"}),
    TEMPERATURE(MetricSection.TEMPERATURES, new String[]{"sensor"}),
    ZFS_ARC(MetricSection.ZFS_ARC, new String[0]),
    ZFS_POOL(MetricSection.ZFS_POOLS, new String[]{"pool", "health", "scan_state"}),
    MD_ARRAY(MetricSection.MD_ARRAYS, new String[]{"array", "level", "sync_action"}, new String[]{"array"}),
    TCP(MetricSection.TCP_CONNECTIONS, new String[]{"state"}),
    SMART(MetricSection.SMART_DEVICES, new String[]{"device", "model"}, new String[]{"device"});

    private final MetricSection section;
    private final String[] identityLabels;
    private final String[] groupingLabels;

    MetricFamily(MetricSection section, String[] identityLabels) {
        this(section, identityLabels, identityLabels);
    }

    MetricFamily(MetricSection section, String[] identityLabels, String[] groupingLabels) {
        this.section = section;
        this.identityLabels = identityLabels;
        this.groupingLabels = groupingLabels;
    }
}
