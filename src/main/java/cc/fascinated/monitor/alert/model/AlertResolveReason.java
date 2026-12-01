package cc.fascinated.monitor.alert.model;

/** Why an alert event was closed. Persisted by name in {@code alert_events.resolve_reason}. */
public enum AlertResolveReason {
    /** The value came back inside the recovery threshold. */
    RECOVERED,
    /** The series stopped reporting for longer than the state TTL. */
    SERIES_GONE,
    /** The rule, its group or the server's membership changed, so the old state no longer applies. */
    RULE_CHANGED
}
