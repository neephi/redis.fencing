package io.github.neephi;

public class LockLostException extends IllegalStateException {
    public LockLostException(String message) {
        super(message);
    }
}