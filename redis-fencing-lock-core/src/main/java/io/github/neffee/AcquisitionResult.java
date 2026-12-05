package io.github.neffee;

public record AcquisitionResult(boolean acquired, FencedLock lock, FailureReason reason) {
    public AcquisitionResult {
        if (acquired && (lock == null || reason != null)) {
            throw new IllegalArgumentException("An acquired result must contain a lock and no failure reason");
        }
        if (!acquired && (lock != null || reason == null)) {
            throw new IllegalArgumentException("A failed result must contain a reason and no lock");
        }
    }

    public static AcquisitionResult acquired(FencedLock lock) {
        return new AcquisitionResult(true, lock, null);
    }

    public static AcquisitionResult failed(FailureReason reason) {
        return new AcquisitionResult(false, null, reason);
    }
}