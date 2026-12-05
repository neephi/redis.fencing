package io.github.neffee.spring;

import io.github.neffee.RedisFunctionInitializer;
import io.github.neffee.test.RedisTestContainer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Testcontainers(disabledWithoutDocker = true)
class SpringDataRedisFunctionExecutorIntegrationTest {
    @Container
    private static final RedisTestContainer REDIS = new RedisTestContainer();

    private LettuceConnectionFactory connectionFactory;
    private SpringDataRedisFunctionExecutor executor;

    @BeforeEach
    void setUp() {
        connectionFactory = new LettuceConnectionFactory(REDIS.getHost(), REDIS.getMappedPort(RedisTestContainer.REDIS_PORT));
        connectionFactory.afterPropertiesSet();
        executor = new SpringDataRedisFunctionExecutor(connectionFactory);
    }

    @AfterEach
    void tearDown() {
        connectionFactory.destroy();
    }

    @Test
    void loadsFunctionsAndExecutesAcquireRenewOwnershipAndRelease() {
        assertTrue(executor.functionLibraries().isEmpty());

        RedisFunctionInitializer.initialize(executor);
        assertTrue(executor.functionLibraries().contains(RedisFunctionInitializer.LIBRARY_NAME));

        String lockKey = "lock:{spring-adapter-test}";
        String tokenKey = "token:{spring-adapter-test}";
        assertEquals(1L, number(executor.callFunction("fencing_acquire", List.of(lockKey, tokenKey), "owner", "5000"), 0));
        assertEquals(1L, number(executor.callFunction("fencing_is_held", List.of(lockKey), "owner")));
        assertEquals(1L, number(executor.callFunction("fencing_renew", List.of(lockKey), "owner", "5000")));
        assertEquals(1L, number(executor.callFunction("fencing_release", List.of(lockKey), "owner")));
        assertEquals(0L, number(executor.callFunction("fencing_is_held", List.of(lockKey), "owner")));
    }

    private static long number(Object response) {
        return ((Number) response).longValue();
    }

    private static long number(Object response, int index) {
        return ((Number) ((List<?>) response).get(index)).longValue();
    }
}