package cc.fascinated.monitor.metrics.server.model;

import lombok.Getter;
import lombok.experimental.Accessors;

/** Dashboard section a metric family is grouped under in the API response. */
@Getter
@Accessors(fluent = true)
public enum MetricSection {
    HOST("host", true),
    PSI("psi", true),
    CPU_CORES("cpuCores", false),
    DISKS("disks", false),
    NETWORKS("networks", false),
    GPUS("gpus", false),
    CONTAINERS("containers", false),
    TEMPERATURES("temperatures", false),
    ZFS_ARC("zfsArc", true),
    ZFS_POOLS("zfsPools", false),
    MD_ARRAYS("mdArrays", false),
    TCP_CONNECTIONS("tcpConnections", false),
    SMART_DEVICES("smartDevices", false);

    private final String jsonKey;
    private final boolean scalar;

    MetricSection(String jsonKey, boolean scalar) {
        this.jsonKey = jsonKey;
        this.scalar = scalar;
    }
}
