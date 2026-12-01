package cc.fascinated.monitor.metrics.platform.catalog;

import lombok.Getter;
import lombok.experimental.Accessors;

/** Section of the admin metrics response, and the JSON key it is served under. */
@Getter
@Accessors(fluent = true)
public enum PlatformSection {
    OVERVIEW("overview"),
    FLEET("fleet"),
    INGEST("ingest"),
    AGENTS("agents"),
    VM("vm"),
    JVM("jvm"),
    HTTP("http"),
    ALERTS("alerts");

    private final String jsonKey;

    PlatformSection(String jsonKey) {
        this.jsonKey = jsonKey;
    }
}
