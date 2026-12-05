package io.github.neephi;

import java.time.Instant;

/** Metadata for the monotonically increasing token issued when a lock is acquired.
 *
 * @param value the token value that consumers can use to reject stale operations
 * @param ownerId the unique owner identifier for the lock
 * @param resource the resource protected by the lock
 * @param issuedAt the time the token was created
 */
public record FencingToken(long value, String ownerId, String resource, Instant issuedAt) {
}