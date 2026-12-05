package io.github.neffee;

import java.util.List;
import java.util.Set;

public interface RedisFunctionExecutor {
    Set<String> functionLibraries();

    void loadFunctionLibrary(String source);

    Object callFunction(String functionName, List<String> keys, String... arguments);
}