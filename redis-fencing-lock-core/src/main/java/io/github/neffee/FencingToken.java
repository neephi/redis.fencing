package io.github.neffee;

import java.time.Instant;

public record FencingToken(long value, String ownerId, String resource, Instant issuedAt) {
}