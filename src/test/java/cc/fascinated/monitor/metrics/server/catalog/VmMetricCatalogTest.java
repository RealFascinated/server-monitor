package cc.fascinated.monitor.metrics.server.catalog;

import cc.fascinated.monitor.metrics.server.series.AgentSeries;
import cc.fascinated.monitor.metrics.server.series.ServerStatusSeries;
import cc.fascinated.monitor.metrics.server.series.DockerSeries;
import cc.fascinated.monitor.metrics.server.series.DiskSeries;
import cc.fascinated.monitor.metrics.server.series.HostSeries;
import cc.fascinated.monitor.metrics.server.series.MdArraySeries;
import cc.fascinated.monitor.metrics.server.series.PsiSeries;
import cc.fascinated.monitor.metrics.server.series.SmartSeries;
import cc.fascinated.monitor.metrics.server.series.TemperatureSeries;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VmMetricCatalogTest {
    @Test
    void familyOf_resolvesHostMetrics() {
        assertEquals(MetricFamily.HOST, VmMetricCatalog.familyOf(HostSeries.CPU_USAGE.metricName()));
    }

    @Test
    void familyOf_resolvesSharedHostPrefixMetricsSeparately() {
        assertEquals(MetricFamily.CPU_CORE, VmMetricCatalog.familyOf("monitor_host_cpu_core_pct"));
        assertEquals(MetricFamily.TEMPERATURE, VmMetricCatalog.familyOf(TemperatureSeries.CELSIUS.metricName()));
    }

    @Test
    void fieldName_stripsPrefixAndCamelCases() {
        assertEquals("cpuUsage", VmMetricCatalog.fieldName(HostSeries.CPU_USAGE));
        assertEquals("usedBytes", VmMetricCatalog.fieldName(DiskSeries.USED_BYTES));
    }

    @Test
    void agentSeries_areNotServedPerServer() {
        assertNull(VmMetricCatalog.familyOf(AgentSeries.RSS_BYTES.metricName()));
        assertFalse(VmMetricCatalog.allGaugeNames().contains(AgentSeries.RSS_BYTES.metricName()));
    }

    @Test
    void clockSeries_mapToHostSectionFields() {
        assertEquals(MetricFamily.HOST, VmMetricCatalog.familyOf(HostSeries.CLOCK_SYNCED.metricName()));
        assertEquals("clockSynced", VmMetricCatalog.fieldName(HostSeries.CLOCK_SYNCED));
        assertEquals("clockOffsetMs", VmMetricCatalog.fieldName(HostSeries.CLOCK_OFFSET_MS));
    }

    @Test
    void smartSeries_mapToSmartDevicesSection() {
        assertEquals(MetricFamily.SMART, VmMetricCatalog.familyOf(SmartSeries.PERCENTAGE_USED.metricName()));
        assertEquals("percentageUsed", VmMetricCatalog.fieldName(SmartSeries.PERCENTAGE_USED));
        assertEquals("dataWrittenBytes", VmMetricCatalog.fieldName(SmartSeries.DATA_WRITTEN_BYTES));
        assertEquals("dataReadBytes", VmMetricCatalog.fieldName(SmartSeries.DATA_READ_BYTES));
        assertEquals("udmaCrcErrors", VmMetricCatalog.fieldName(SmartSeries.UDMA_CRC_ERRORS));
        assertEquals("offlineUncorrectable", VmMetricCatalog.fieldName(SmartSeries.OFFLINE_UNCORRECTABLE));
        assertEquals("startStopCounts", VmMetricCatalog.fieldName(SmartSeries.START_STOP_COUNTS));
        assertEquals("enduranceUsedPercent", VmMetricCatalog.fieldName(SmartSeries.ENDURANCE_USED_PERCENT));
        assertEquals("smartDevices", MetricFamily.SMART.section().jsonKey());
        assertEquals(List.of("device"), List.of(MetricFamily.SMART.groupingLabels()));
    }

    @Test
    void mdArraySeries_mapToMdArraysSectionFields() {
        assertEquals(MetricFamily.MD_ARRAY, VmMetricCatalog.familyOf(MdArraySeries.DEGRADED.metricName()));
        assertEquals("degraded", VmMetricCatalog.fieldName(MdArraySeries.DEGRADED));
        assertEquals("disksActive", VmMetricCatalog.fieldName(MdArraySeries.DISKS_ACTIVE));
        assertEquals("disksFailed", VmMetricCatalog.fieldName(MdArraySeries.DISKS_FAILED));
        assertEquals("syncPercent", VmMetricCatalog.fieldName(MdArraySeries.SYNC_PERCENT));
        assertEquals("syncSpeedKbps", VmMetricCatalog.fieldName(MdArraySeries.SYNC_SPEED_KBPS));
        assertEquals("mdArrays", MetricFamily.MD_ARRAY.section().jsonKey());
        assertEquals(List.of("array"), List.of(MetricFamily.MD_ARRAY.groupingLabels()));
        assertTrue(VmMetricCatalog.alertable().containsKey(MdArraySeries.DEGRADED.metricName()));
        assertTrue(VmMetricCatalog.alertable().containsKey(MdArraySeries.DISKS_FAILED.metricName()));
        assertFalse(VmMetricCatalog.alertable().containsKey(MdArraySeries.DISKS_TOTAL.metricName()));
    }

    @Test
    void memoryDirtyAndWritebackSeries_mapToHostSectionFields() {
        assertEquals("memDirtyBytes", VmMetricCatalog.fieldName(HostSeries.MEM_DIRTY_BYTES));
        assertEquals("memWritebackBytes", VmMetricCatalog.fieldName(HostSeries.MEM_WRITEBACK_BYTES));
        assertTrue(VmMetricCatalog.alertable().containsKey(HostSeries.MEM_DIRTY_BYTES.metricName()));
        assertTrue(VmMetricCatalog.alertable().containsKey(HostSeries.MEM_WRITEBACK_BYTES.metricName()));
    }

    @Test
    void pageCacheHitPercent_mapsToHostSectionField() {
        assertEquals(MetricFamily.HOST, VmMetricCatalog.familyOf(HostSeries.PAGE_CACHE_HIT_PERCENT.metricName()));
        assertEquals("pageCacheHitPercent", VmMetricCatalog.fieldName(HostSeries.PAGE_CACHE_HIT_PERCENT));
    }

    @Test
    void psiSeries_mapToPsiSectionFields() {
        assertEquals(MetricFamily.PSI, VmMetricCatalog.familyOf(PsiSeries.CPU_SOME_AVG10_PCT.metricName()));
        assertEquals("cpuSomeAvg10Pct", VmMetricCatalog.fieldName(PsiSeries.CPU_SOME_AVG10_PCT));
        assertEquals("memoryFullAvg300Pct", VmMetricCatalog.fieldName(PsiSeries.MEMORY_FULL_AVG300_PCT));
        assertEquals("ioSomeTotalMs", VmMetricCatalog.fieldName(PsiSeries.IO_SOME_TOTAL_MS));
        assertEquals("psi", MetricFamily.PSI.section().jsonKey());
        assertTrue(VmMetricCatalog.alertable().containsKey(PsiSeries.IO_SOME_AVG300_PCT.metricName()));
        assertFalse(VmMetricCatalog.alertable().containsKey(PsiSeries.IO_SOME_AVG10_PCT.metricName()));
    }

    @Test
    void dockerIoSeries_mapToContainerSectionFields() {
        assertEquals(MetricFamily.DOCKER, VmMetricCatalog.familyOf(DockerSeries.NETWORK_RX_BYTES_PER_SECOND.metricName()));
        assertEquals("networkRxBytesPerSecond", VmMetricCatalog.fieldName(DockerSeries.NETWORK_RX_BYTES_PER_SECOND));
        assertEquals("blockWriteBytesPerSecond", VmMetricCatalog.fieldName(DockerSeries.BLOCK_WRITE_BYTES_PER_SECOND));
    }

    @Test
    void rebootRequired_mapsToHostSectionField() {
        assertEquals(MetricFamily.HOST, VmMetricCatalog.familyOf(HostSeries.REBOOT_REQUIRED.metricName()));
        assertEquals("rebootRequired", VmMetricCatalog.fieldName(HostSeries.REBOOT_REQUIRED));
        assertTrue(VmMetricCatalog.alertable().containsKey(HostSeries.REBOOT_REQUIRED.metricName()));
    }

    @Test
    void tcpQualityAndConntrackSeriesAreAlertable() {
        assertEquals("tcpRetransSegmentsPerSecond", VmMetricCatalog.fieldName(HostSeries.TCP_RETRANS_SEGMENTS_PER_SECOND));
        assertEquals("conntrackUsagePercent", VmMetricCatalog.fieldName(HostSeries.CONNTRACK_USAGE_PERCENT));
        assertTrue(VmMetricCatalog.alertable().containsKey(HostSeries.TCP_RETRANS_SEGMENTS_PER_SECOND.metricName()));
        assertTrue(VmMetricCatalog.alertable().containsKey(HostSeries.TCP_LISTEN_OVERFLOWS_PER_SECOND.metricName()));
        assertTrue(VmMetricCatalog.alertable().containsKey(HostSeries.TCP_LISTEN_DROPS_PER_SECOND.metricName()));
        assertTrue(VmMetricCatalog.alertable().containsKey(HostSeries.CONNTRACK_USAGE_PERCENT.metricName()));
        assertFalse(VmMetricCatalog.alertable().containsKey(HostSeries.CONNTRACK_ENTRIES.metricName()));
    }

    @Test
    void selectorForServer_selectsByServerAndExcludesAgentAndStatusSeries() {
        assertEquals(
                "{server_id=\"42\",__name__!~\"monitor_agent_.*|monitor_server_up\"}",
                VmMetricCatalog.selectorForServer(42L)
        );
    }

    @Test
    void selectorForServer_doesNotGrowWithTheCatalog() {
        assertTrue(VmMetricCatalog.selectorForServer(42L).length() < 100);
    }

    @Test
    void selectorForServer_excludedNamesAreNotServedPerServer() {
        assertTrue(AgentSeries.RSS_BYTES.metricName().startsWith(AgentSeries.METRIC_NAME_PREFIX));
        for (AgentSeries series : AgentSeries.values()) {
            assertTrue(series.metricName().startsWith(AgentSeries.METRIC_NAME_PREFIX), series.metricName());
        }
        assertNull(VmMetricCatalog.familyOf(ServerStatusSeries.UP.metricName()));
    }

    @Test
    void selectorForServers_buildsMultiServerSelector() {
        String selector = VmMetricCatalog.selectorForServers(
                List.of(1L, 2L),
                List.of(HostSeries.CPU_USAGE, HostSeries.MEM_USAGE)
        );
        assertTrue(selector.contains("server_id=~\"1|2\""), selector);
        assertTrue(selector.contains("monitor_host_cpu_usage"));
        assertTrue(selector.contains("monitor_host_mem_usage"));
    }

    @Test
    void allGaugeNames_isNonEmpty() {
        assertNotNull(VmMetricCatalog.allGaugeNames());
        assertTrue(VmMetricCatalog.allGaugeNames().size() > 50);
    }
}
