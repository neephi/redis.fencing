package io.github.neffee;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Objects;

public final class RedisFunctionInitializer {
    public static final String LIBRARY_NAME = "fencing";
    private static final String RESOURCE = "/META-INF/redis/functions/fencing.lua";

    private RedisFunctionInitializer() {
    }

    public static void initialize(RedisFunctionExecutor executor) {
        Objects.requireNonNull(executor, "executor");
        if (executor.functionLibraries().contains(LIBRARY_NAME)) {
            return;
        }
        try (InputStream input = RedisFunctionInitializer.class.getResourceAsStream(RESOURCE)) {
            if (input == null) {
                throw new IllegalStateException("Redis function library is missing: " + RESOURCE);
            }
            executor.loadFunctionLibrary(new String(input.readAllBytes(), StandardCharsets.UTF_8));
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to read Redis function library", exception);
        } catch (RuntimeException exception) {
            if (!executor.functionLibraries().contains(LIBRARY_NAME)) {
                throw exception;
            }
        }
    }
}