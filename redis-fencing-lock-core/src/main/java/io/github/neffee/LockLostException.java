package io.github.neffee;

public class LockLostException extends IllegalStateException {
    public LockLostException(String message) {
        super(message);
    }
}