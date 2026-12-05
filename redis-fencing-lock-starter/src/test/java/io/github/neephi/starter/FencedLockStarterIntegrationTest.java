package io.github.neephi.starter;

import io.github.neephi.AcquisitionResult;
import io.github.neephi.FencedLock;
import io.github.neephi.FencedLockManager;
import io.github.neephi.FailureReason;
import io.github.neephi.spring.FencedLockAutoConfiguration;
import io.github.neephi.test.RedisTestContainer;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.autoconfigure.data.redis.RedisAutoConfiguration;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.Duration;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Testcontainers(disabledWithoutDocker = true)
class FencedLockStarterIntegrationTest {
    @Container
    private static final RedisTestContainer REDIS = new RedisTestContainer();

    @Test
    void autoConfiguresManagerAndOperatesAgainstRedis() {
        new ApplicationContextRunner()
                .withConfiguration(AutoConfigurations.of(RedisAutoConfiguration.class, FencedLockAutoConfiguration.class))
                .withPropertyValues(
                        "spring.data.redis.host=" + REDIS.getHost(),
                        "spring.data.redis.port=" + REDIS.getMappedPort(RedisTestContainer.REDIS_PORT),
                        "redis-fencing-lock.owner-id=starter-integration",
                        "redis-fencing-lock.default-lease=5s")
                .run(context -> {
                    assertTrue(context.isRunning());
                    FencedLockManager manager = context.getBean(FencedLockManager.class);
                    assertNotNull(manager);
                    String resource = "starter-integration:" + UUID.randomUUID();

                    try (FencedLock lock = manager.acquire(resource)) {
                        assertEquals(1L, lock.token());
                        assertTrue(lock.tokenInfo().ownerId().startsWith("starter-integration:"));
                        AcquisitionResult contended = manager.tryAcquireResult(resource, Duration.ZERO, Duration.ofSeconds(5));
                        assertEquals(FailureReason.CONTENDED, contended.reason());
                    }

                    try (FencedLock next = manager.acquire(resource)) {
                        assertEquals(2L, next.token());
                    }
                });
    }
}