package io.github.neephi;

/**
 * Describes whether a lock acquisition attempt succeeded and, if not, why it failed.
 *
 * @param acquired whether the lock was acquired
 * @param lock the acquired lock, or {@code null} when acquisition failed
 * @param reason the failure reason, or {@code null} when acquisition succeeded
 */
public record AcquisitionResult(boolean acquired, FencedLock lock, FailureReason reason) {
    /**
     * Validates that a successful result contains only a lock and a failed result contains only a reason.
     *
     * @param acquired whether the lock was acquired
     * @param lock the acquired lock, or {@code null} when acquisition failed
     * @param reason the failure reason, or {@code null} when acquisition succeeded
     * @throws IllegalArgumentException if the values do not match the acquisition outcome
     */
    public AcquisitionResult {
        if (acquired && (lock == null || reason != null)) {
            throw new IllegalArgumentException("An acquired result must contain a lock and no failure reason");
        }
        if (!acquired && (lock != null || reason == null)) {
            throw new IllegalArgumentException("A failed result must contain a reason and no lock");
        }
    }

    /**
     * Creates a successful acquisition result.
     *
     * @param lock the acquired lock
     * @return a successful result containing the lock
     */
    public static AcquisitionResult acquired(FencedLock lock) {
        return new AcquisitionResult(true, lock, null);
    }

    /**
     * Creates a failed acquisition result.
     *
     * @param reason why the lock was not acquired
     * @return a failed result containing the reason
     */
    public static AcquisitionResult failed(FailureReason reason) {
        return new AcquisitionResult(false, null, reason);
    }
}