package io.github.neephi;

import java.time.Duration;
import java.util.Objects;

/** Configuration for lock ownership, leases, retries, and the optional renewal watchdog.
 *
 * @param ownerId prefix used to create unique lock owner identifiers
 * @param defaultLease lease duration used by {@link FencedLockManager#acquire(String)}
 * @param watchdogEnabled whether active locks are renewed automatically
 * @param watchdogInterval delay between watchdog renewal passes; must be shorter than each lease
 * @param retryInterval delay between acquisition attempts
 */
public record LockManagerConfig(
        String ownerId,
        Duration defaultLease,
        boolean watchdogEnabled,
        Duration watchdogInterval,
        Duration retryInterval) {

    /**
     * Validates the owner identifier and positive durations.
     *
     * @param ownerId prefix used to create unique lock owner identifiers
     * @param defaultLease lease duration used by {@link FencedLockManager#acquire(String)}
     * @param watchdogEnabled whether active locks are renewed automatically
     * @param watchdogInterval delay between watchdog renewal passes
     * @param retryInterval delay between acquisition attempts
     * @throws IllegalArgumentException if the owner identifier is blank or a duration is less than one millisecond
     * @throws NullPointerException if a required duration is {@code null}
     */
    public LockManagerConfig {
        if (ownerId == null || ownerId.isBlank()) {
            throw new IllegalArgumentException("ownerId must not be blank");
        }
        validateDuration(defaultLease, "defaultLease");
        validateDuration(watchdogInterval, "watchdogInterval");
        validateDuration(retryInterval, "retryInterval");
    }

    /**
     * Creates a configuration with a 30-second default lease, disabled watchdog, 10-second watchdog interval,
     * and 100-millisecond retry interval.
     *
     * @return the default lock manager configuration
     */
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