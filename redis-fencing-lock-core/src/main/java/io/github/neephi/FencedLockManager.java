package io.github.neephi;

import java.time.Duration;
import java.util.Optional;

public interface FencedLockManager {
    FencedLock acquire(String resource);

    FencedLock acquire(String resource, Duration lease);

    Optional<FencedLock> tryAcquire(String resource, Duration waitTime, Duration lease);

    AcquisitionResult tryAcquireResult(String resource, Duration waitTime, Duration lease);
}