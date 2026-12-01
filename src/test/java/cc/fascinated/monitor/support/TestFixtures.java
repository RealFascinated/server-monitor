package cc.fascinated.monitor.support;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.Instant;
import java.util.zip.GZIPOutputStream;

public final class TestFixtures {
    private TestFixtures() {}

    public static byte[] gzip(byte[] data) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (GZIPOutputStream gzip = new GZIPOutputStream(out)) {
            gzip.write(data);
        }
        return out.toByteArray();
    }

    public static long[] metricWindow() {
        long to = Instant.now().getEpochSecond();
        return new long[]{to - 3600, to};
    }

    public static String ingestPayloadWithAgentMetrics() {
        return minimalIngestPayload().replace(
                "\"diskMetrics\": []",
                "\"diskMetrics\": [], \"agentMetrics\": {\"rssBytes\": 20000000, \"goroutines\": 14, "
                        + "\"heapInUseBytes\": 5000000, \"openFds\": 12, \"uptimeSeconds\": 90, "
                        + "\"lastPushDurationMs\": 40, \"lastPushPayloadBytes\": 2048, \"pushFailuresTotal\": 0, "
                        + "\"bufferedSamples\": 3, \"bufferedBytes\": 4096, \"bufferOldestAgeSeconds\": 15, "
                        + "\"bufferDroppedTotal\": 0}");
    }

    public static String ingestPayloadWithTcpQuality() {
        return minimalIngestPayload()
                .replace("\"memoryTotal\": 8192",
                        "\"memoryTotal\": 8192, \"tcpRetransSegmentsPerSecond\": 3.5, "
                                + "\"tcpListenOverflowsPerSecond\": 0.0, \"tcpListenDropsPerSecond\": 0.0, "
                                + "\"conntrackEntries\": 512, \"conntrackMax\": 65536, "
                                + "\"conntrackUsagePercent\": 0.78, \"rebootRequired\": true")
                .replace("\"interfaceMetrics\": []",
                        "\"interfaceMetrics\": [{\"interfaceName\": \"eth0\", \"rxBytesPerSecond\": 1024, "
                                + "\"txBytesPerSecond\": 512, \"rxDropsPerSecond\": 2, \"txDropsPerSecond\": 1}]");
    }

    public static String ingestPayloadWithClockAndContainerIo() {
        return minimalIngestPayload()
                .replace("\"memoryTotal\": 8192",
                        "\"memoryTotal\": 8192, \"clockSynced\": true, \"clockErrorMs\": 1.5, \"clockOffsetMs\": -0.25")
                .replace("\"diskMetrics\": []",
                        "\"diskMetrics\": [], \"dockerContainers\": [{\"containerName\": \"web\", \"cpuUsage\": 1.5, "
                                + "\"memoryUsage\": 1024, \"networkRxBytesPerSecond\": 100, \"networkTxBytesPerSecond\": 50, "
                                + "\"blockReadBytesPerSecond\": 4096, \"blockWriteBytesPerSecond\": 0}]");
    }

    public static String ingestPayloadWithSmart() {
        return minimalIngestPayload().replace("\"diskMetrics\": []",
                "\"diskMetrics\": [], \"smartMetrics\": ["
                        + "{\"device\": \"sda\", \"model\": \"WDC WD40EFRX\", \"healthPassed\": true, "
                        + "\"temperatureCelsius\": 34, \"powerOnHours\": 41234, \"powerCycleCount\": 214, "
                        + "\"reallocatedSectors\": 8, \"reallocatedEvents\": 3, \"pendingSectors\": 0, "
                        + "\"reportedUncorrect\": 0, \"offlineUncorrectable\": 0, \"udmaCrcErrors\": 12, "
                        + "\"loadCycleCount\": 19042, \"startStopCounts\": 301, \"powerOffRetracts\": 41, "
                        + "\"heliumPercent\": 100, \"errorLogEntries\": 7, "
                        + "\"dataWrittenBytes\": 512000, \"dataReadBytes\": 1024000},"
                        + "{\"device\": \"sdf\", \"model\": \"Samsung SSD 870 EVO\", \"healthPassed\": true, "
                        + "\"powerOnHours\": 29788, \"enduranceUsedPercent\": 2, \"dataWrittenBytes\": 11874000000},"
                        + "{\"device\": \"nvme0\", \"model\": \"Samsung SSD 980 PRO\", \"healthPassed\": true, "
                        + "\"percentageUsed\": 4, \"availableSpare\": 96, \"mediaErrors\": 0, \"unsafeShutdowns\": 7, "
                        + "\"dataWrittenBytes\": 1024000000, \"dataReadBytes\": 512000000}]");
    }

    public static String ingestPayloadWithMdArrays() {
        return minimalIngestPayload()
                .replace("\"memoryTotal\": 8192",
                        "\"memoryTotal\": 8192, \"memoryDirtyBytes\": 1048576, \"memoryWritebackBytes\": 524288")
                .replace("\"diskMetrics\": []",
                        "\"diskMetrics\": [], \"mdArrayMetrics\": ["
                                + "{\"name\": \"md0\", \"level\": \"raid1\", \"disksTotal\": 2, \"disksActive\": 1, "
                                + "\"disksFailed\": 1, \"degraded\": true, \"syncAction\": \"resync\", "
                                + "\"syncPercent\": 42.5, \"syncSpeedKBps\": 2048, \"syncFinishMinutes\": 12.5},"
                                + "{\"name\": \"md1\", \"level\": \"raid5\", \"disksTotal\": 4, \"disksActive\": 4, "
                                + "\"disksFailed\": 0, \"degraded\": false, \"syncAction\": \"idle\"}]");
    }

    public static String ingestPayloadWithPageCacheHitPercent() {
        return minimalIngestPayload()
                .replace("\"memoryTotal\": 8192",
                        "\"memoryTotal\": 8192, \"pageCacheHitPercent\": 97.5");
    }

    /** A sample as the agent's push buffer would send it: the normal payload plus its own timestamp. */
    public static String ingestPayloadAt(long timestamp) {
        return minimalIngestPayload().replaceFirst("\"agentVersion\": \"1.0.0\",",
                "\"agentVersion\": \"1.0.0\", \"timestamp\": " + timestamp + ",");
    }

    public static String batchPayload(Long sentAt, long... timestamps) {
        StringBuilder samples = new StringBuilder();
        for (int i = 0; i < timestamps.length; i++) {
            if (i > 0) {
                samples.append(',');
            }
            samples.append(ingestPayloadAt(timestamps[i]));
        }
        return "{" + (sentAt == null ? "" : "\"sentAt\": " + sentAt + ",") + "\"samples\": [" + samples + "]}";
    }

    public static String minimalIngestPayload() {
        return """
                {
                  "agentVersion": "1.0.0",
                  "serverDetails": {
                    "ip": "127.0.0.1",
                    "osName": "Linux",
                    "osVersion": "6.0",
                    "kernelVersion": "6.0.0",
                    "cpuModel": "Test CPU",
                    "coreCount": 4,
                    "threadCount": 8,
                    "uptimeSeconds": 3600
                  },
                  "serverMetrics": {
                    "cpuUsage": 12.5,
                    "memoryUsage": 1024,
                    "memoryTotal": 8192
                  },
                  "interfaceMetrics": [],
                  "diskMetrics": []
                }
                """;
    }
}
