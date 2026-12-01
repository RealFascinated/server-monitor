package cc.fascinated.monitor.server.inventory;

/** Static server inventory plus the latest CPU, memory and disk snapshots. */
public record ServerInventoryResponse(
        String ip,
        Integer coreCount,
        Integer threadCount,
        String cpuModel,
        Integer socketCount,
        String osName,
        String osVersion,
        String kernelVersion
) {
    /** Builds the response from the stored inventory row. */
    public static ServerInventoryResponse from(ServerInventoryRow inventory) {
        return new ServerInventoryResponse(
                inventory.getIp(),
                inventory.getCoreCount(),
                inventory.getThreadCount(),
                inventory.getCpuModel(),
                inventory.getSocketCount(),
                inventory.getOsName(),
                inventory.getOsVersion(),
                inventory.getKernelVersion()
        );
    }
}
