package cc.fascinated.monitor.metrics.vm;

import cc.fascinated.monitor.metrics.server.series.DiskSeries;
import cc.fascinated.monitor.metrics.server.series.HostSeries;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VmMetricsReaderTest {
    @Test
    void latestMetricsPushesPerMetricLabelFiltersIntoOneSelector() {
        Map<String, String> rootDisk = Map.of("disk", "/");
        String promql = VmMetricsReader.latestMetricsPromql(
                List.of(HostSeries.CPU_USAGE, HostSeries.MEM_USAGE, DiskSeries.USED_BYTES, DiskSeries.TOTAL_BYTES),
                List.of(1L, 2L),
                Map.of(DiskSeries.USED_BYTES, rootDisk, DiskSeries.TOTAL_BYTES, rootDisk)
        );
        String[] branches = promql.split(" or ");
        assertEquals(2, branches.length);
        assertFalse(branches[0].contains("disk=\"/\""));
        assertTrue(branches[1].contains("disk=\"/\""));
        for (String branch : branches) {
            assertTrue(branch.contains("1|2"));
        }
    }
}
