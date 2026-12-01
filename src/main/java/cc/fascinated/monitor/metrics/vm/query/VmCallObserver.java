package cc.fascinated.monitor.metrics.vm.query;

/** Observes the calls the VictoriaMetrics clients make, so they can be counted without the clients knowing who counts. */
public interface VmCallObserver {
    /** Records one VictoriaMetrics query with its duration and whether it succeeded. */
    void recordVmQuery(double durationSeconds, boolean success);

    /** Records one VictoriaMetrics write with its duration and whether it succeeded. */
    void recordVmWrite(double durationSeconds, boolean success);
}
