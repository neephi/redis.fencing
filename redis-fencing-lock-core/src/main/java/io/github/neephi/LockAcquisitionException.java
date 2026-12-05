package io.github.neephi;

/** Indicates that a blocking lock acquisition could not complete. */
public class LockAcquisitionException extends RuntimeException {
    /**
     * Creates an acquisition exception with a detail message.
     *
     * @param message the detail message
     */
    public LockAcquisitionException(String message) {
        super(message);
    }

    /**
     * Creates an acquisition exception with a detail message and cause.
     *
     * @param message the detail message
     * @param cause the underlying cause
     */
    public LockAcquisitionException(String message, Throwable cause) {
        super(message, cause);
    }
}