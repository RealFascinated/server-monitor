package cc.fascinated.monitor.metrics.platform.catalog;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlatformMetricFamilyTest {
    @Test
    void agentFamilies_liveInTheirOwnSection() {
        List<PlatformMetricFamily> agents = PlatformMetricFamily.forSection(PlatformSection.AGENTS);
        assertFalse(agents.isEmpty());
        assertTrue(agents.stream().noneMatch(PlatformMetricFamily::counter));
        assertEquals("agents", PlatformSection.AGENTS.jsonKey());
    }
}
