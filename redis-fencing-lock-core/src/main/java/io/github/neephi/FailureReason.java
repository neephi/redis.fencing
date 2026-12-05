package io.github.neephi;

/** Describes why a non-blocking or timed lock acquisition did not acquire the lock. */
public enum FailureReason {
    /** Another owner held the lock when an immediate acquisition was attempted. */
    CONTENDED,
    /** The lock was not acquired before the requested wait time elapsed. */
    WAIT_TIMEOUT,
    /** The acquisition wait was interrupted. */
    INTERRUPTED
}