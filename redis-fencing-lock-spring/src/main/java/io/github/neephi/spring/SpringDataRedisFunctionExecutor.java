package io.github.neephi.spring;

import io.github.neephi.RedisFunctionExecutor;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisCallback;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.serializer.StringRedisSerializer;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Executes fencing Redis Functions through Spring Data Redis. */
public final class SpringDataRedisFunctionExecutor implements RedisFunctionExecutor {
    private static final StringRedisSerializer SERIALIZER = new StringRedisSerializer();
    private final RedisTemplate<String, Object> redisTemplate;

    /**
     * Creates an executor backed by the supplied Redis connection factory.
     *
     * @param connectionFactory Spring Data Redis connection factory
     */
    public SpringDataRedisFunctionExecutor(RedisConnectionFactory connectionFactory) {
        redisTemplate = new RedisTemplate<>();
        redisTemplate.setConnectionFactory(connectionFactory);
        redisTemplate.setKeySerializer(SERIALIZER);
        redisTemplate.setValueSerializer(SERIALIZER);
        redisTemplate.afterPropertiesSet();
    }

    @Override
    public Set<String> functionLibraries() {
        Object result = redisTemplate.execute((RedisCallback<Object>) connection -> connection.execute("FUNCTION", bytes("LIST")));
        Set<String> names = new LinkedHashSet<>();
        collectStrings(result, names);
        return names;
    }

    @Override
    public void loadFunctionLibrary(String source) {
        redisTemplate.execute((RedisCallback<Object>) connection -> connection.execute(
                "FUNCTION", bytes("LOAD"), bytes(source)));
    }

    @Override
    public Object callFunction(String functionName, List<String> keys, String... arguments) {
        List<byte[]> commandArguments = new ArrayList<>();
        commandArguments.add(bytes(functionName));
        commandArguments.add(bytes(Integer.toString(keys.size())));
        keys.stream().map(SpringDataRedisFunctionExecutor::bytes).forEach(commandArguments::add);
        Arrays.stream(arguments).map(SpringDataRedisFunctionExecutor::bytes).forEach(commandArguments::add);
        byte[][] args = commandArguments.toArray(byte[][]::new);
        return redisTemplate.execute((RedisCallback<Object>) connection -> connection.execute("FCALL", args));
    }

    private static byte[] bytes(String value) {
        return value.getBytes(StandardCharsets.UTF_8);
    }

    private static void collectStrings(Object value, Set<String> strings) {
        if (value instanceof byte[] bytes) {
            strings.add(new String(bytes, StandardCharsets.UTF_8));
        } else if (value instanceof String string) {
            strings.add(string);
        } else if (value instanceof List<?> list) {
            list.forEach(item -> collectStrings(item, strings));
        } else if (value instanceof Object[] array) {
            Arrays.stream(array).forEach(item -> collectStrings(item, strings));
        } else if (value instanceof java.util.Map<?, ?> map) {
            map.forEach((key, nested) -> {
                collectStrings(key, strings);
                collectStrings(nested, strings);
            });
        }
    }
}