package cc.fascinated.monitor.alert.destination;

/** Result of delivering one batch to one destination; {@link #label()} is the platform metric label value. */
public enum AlertDeliveryOutcome {
    SENT,
    FAILED;

    /** Label the outcome is counted and reported under. */
    public String label() {
        return name().toLowerCase();
    }
}
