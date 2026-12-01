package cc.fascinated.monitor.alert.model;

/** What happened to an alert, which decides the notification that is sent. */
public enum AlertTransition {
    FIRING,
    REPEAT,
    /** A silenced alert got worse than it was when silenced, so it speaks up again. */
    ESCALATED,
    RESOLVED
}
