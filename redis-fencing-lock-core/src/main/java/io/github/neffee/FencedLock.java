package io.github.neffee;

import java.time.Instant;

public interface FencedLock extends AutoCloseable {
    String resource();

    String ownerId();

    long token();

    FencingToken tokenInfo();

    Instant expiresAt();

    boolean isHeld();

    void renew();

    @Override
    void close();
}