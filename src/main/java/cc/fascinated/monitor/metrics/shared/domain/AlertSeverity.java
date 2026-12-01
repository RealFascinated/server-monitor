package cc.fascinated.monitor.metrics.shared.domain;

import lombok.Getter;
import lombok.experimental.Accessors;

/** Severity of an alert, carrying the label and colour the UI shows. */
@Getter
@Accessors(fluent = true)
public enum AlertSeverity {
    WARNING("Warning", 0xFCD452),
    CRITICAL("Critical", 0xDC2626);

    private final String label;
    private final int color;

    AlertSeverity(String label, int color) {
        this.label = label;
        this.color = color;
    }
}
