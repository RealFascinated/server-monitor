package cc.fascinated.monitor.metrics.vm.query;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PromqlQueryBuilderTest {
    @Test
    void ratePerMinute() {
        assertEquals(
                "rate(monitor_platform_ingests_total[1m]) * 60",
                PromqlQueryBuilder.metric("monitor_platform_ingests_total").rate("1m").multiply(60).build()
        );
    }
}
