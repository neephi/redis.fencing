package io.github.neephi;

/** Indicates that a lock handle no longer owns its resource in Redis. */
public class LockLostException extends IllegalStateException {
    /**
     * Creates a lock-lost exception with a detail message.
     *
     * @param message the detail message
     */
    public LockLostException(String message) {
        super(message);
    }
}