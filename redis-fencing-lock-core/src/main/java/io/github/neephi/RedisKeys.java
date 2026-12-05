package io.github.neephi;

import java.util.Objects;

/** Builds Redis key names for fencing locks with a shared Cluster hash tag. */
public final class RedisKeys {
    private RedisKeys() {
    }

    /**
     * Creates the lock key for a resource.
     *
     * @param resource non-blank resource name without braces
     * @return a key in the form {@code lock:{resource}}
     */
    public static String lockKey(String resource) {
        return "lock:{" + validatedResource(resource) + "}";
    }

    /**
     * Creates the fencing-token counter key for a resource.
     *
     * @param resource non-blank resource name without braces
     * @return a key in the form {@code token:{resource}}
     */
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