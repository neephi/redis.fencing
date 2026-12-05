package io.github.neephi;

import java.util.List;
import java.util.Set;

/** Executes the Redis commands required by the fencing lock implementation. */
public interface RedisFunctionExecutor {
    /** @return names of Redis Function libraries currently loaded by the server */
    Set<String> functionLibraries();

    /**
     * Loads a Redis Function library from its source text.
     *
     * @param source Redis Function library source
     */
    void loadFunctionLibrary(String source);

    /**
     * Calls a Redis Function with the supplied keys and arguments.
     *
     * @param functionName name of the function to call
     * @param keys Redis keys passed to the function
     * @param arguments string arguments passed to the function
     * @return the Redis response in the representation provided by the implementation
     */
    Object callFunction(String functionName, List<String> keys, String... arguments);
}