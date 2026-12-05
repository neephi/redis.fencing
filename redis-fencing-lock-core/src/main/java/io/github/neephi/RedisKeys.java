package io.github.neephi;

import java.util.Objects;

public final class RedisKeys {
    private RedisKeys() {
    }

    public static String lockKey(String resource) {
        return "lock:{" + validatedResource(resource) + "}";
    }

    public static String tokenKey(String resource) {
        return "token:{" + validatedResource(resource) + "}";
    }

    private static String validatedResource(String resource) {
        Objects.requireNonNull(resource, "resource");
        if (resource.isBlank() || resource.indexOf('{') >= 0 || resource.indexOf('}') >= 0) {
            throw new IllegalArgumentException("resource must be non-blank and must not contain '{' or '}'");
        }
        return resource;
    }
}