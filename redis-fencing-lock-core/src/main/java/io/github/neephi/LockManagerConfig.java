package io.github.neephi;

import java.time.Duration;
import java.util.Objects;

public record LockManagerConfig(
        String ownerId,
        Duration defaultLease,
        boolean watchdogEnabled,
        Duration watchdogInterval,
        Duration retryInterval) {

    public LockManagerConfig {
        if (ownerId == null || ownerId.isBlank()) {
            throw new IllegalArgumentException("ownerId must not be blank");
        }
        validateDuration(defaultLease, "defaultLease");
        validateDuration(watchdogInterval, "watchdogInterval");
        validateDuration(retryInterval, "retryInterval");
    }

    public static LockManagerConfig defaults() {
        return new LockManagerConfig("fencing-lock", Duration.ofSeconds(30), false,
                Duration.ofSeconds(10), Duration.ofMillis(100));
    }

    private static void validateDuration(Duration duration, String name) {
        Objects.requireNonNull(duration, name + " must not be null");
        if (duration.isZero() || duration.isNegative() || duration.toMillis() < 1) {
            throw new IllegalArgumentException(name + " must be at least one millisecond");
        }
    }
}