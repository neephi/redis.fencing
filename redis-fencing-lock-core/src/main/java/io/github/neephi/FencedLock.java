package io.github.neephi;

import java.time.Instant;

/** A Redis-backed lock handle with a fencing token and lease management operations. */
public interface FencedLock extends AutoCloseable {
    /** @return the resource name protected by this lock */
    String resource();

    /** @return the unique owner identifier stored in Redis for this lock */
    String ownerId();

    /** @return the monotonically increasing fencing token assigned at acquisition */
    long token();

    /** @return metadata for the fencing token assigned at acquisition */
    FencingToken tokenInfo();

    /** @return the current expected lease expiration time */
    Instant expiresAt();

    /**
     * Checks whether this lock's owner still holds the resource in Redis.
     *
     * @return {@code true} if this lock is still held by its owner
     */
    boolean isHeld();

    /** Renews this lock's lease for its configured lease duration. */
    void renew();

    /** Releases this lock if it is still owned by this handle. */
    @Override
    void close();
}