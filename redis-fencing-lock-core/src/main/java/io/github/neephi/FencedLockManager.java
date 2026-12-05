package io.github.neephi;

import java.time.Duration;
import java.util.Optional;

/** Acquires Redis-backed locks and assigns monotonically increasing fencing tokens. */
public interface FencedLockManager {
    /**
     * Waits until a lock is acquired using the configured default lease.
     *
     * @param resource the resource to lock
     * @return the acquired lock
     * @throws LockAcquisitionException if the waiting thread is interrupted
     */
    FencedLock acquire(String resource);

    /**
     * Waits until a lock is acquired using the specified lease duration.
     *
     * @param resource the resource to lock
     * @param lease how long the lock remains valid without renewal
     * @return the acquired lock
     * @throws LockAcquisitionException if the waiting thread is interrupted
     */
    FencedLock acquire(String resource, Duration lease);

    /**
     * Attempts to acquire a lock, waiting for at most the specified time.
     *
     * @param resource the resource to lock
     * @param waitTime maximum time to wait for acquisition
     * @param lease how long the acquired lock remains valid without renewal
     * @return the acquired lock, or an empty optional if it was not acquired
     */
    Optional<FencedLock> tryAcquire(String resource, Duration waitTime, Duration lease);

    /**
     * Attempts to acquire a lock and reports why acquisition did not succeed.
     *
     * @param resource the resource to lock
     * @param waitTime maximum time to wait for acquisition
     * @param lease how long the acquired lock remains valid without renewal
     * @return the acquisition outcome and either its lock or failure reason
     */
    AcquisitionResult tryAcquireResult(String resource, Duration waitTime, Duration lease);
}