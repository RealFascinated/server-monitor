package cc.fascinated.monitor.common.util;

import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/** Helpers for work that must only happen once the surrounding transaction has committed. */
public final class TransactionUtils {
    private TransactionUtils() {
    }

    /**
     * Runs the action after the current transaction commits, so side effects never describe state that may still
     * roll back. Runs immediately when no transaction is active.
     *
     * @param action the work to defer
     */
    public static void afterCommit(Runnable action) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            action.run();
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                action.run();
            }
        });
    }
}
