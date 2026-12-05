package io.github.neffee;

import io.github.neffee.spring.SpringDataRedisFunctionExecutor;
import io.github.neffee.test.RedisTestContainer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;

import java.time.Duration;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Testcontainers(disabledWithoutDocker = true)
class RedisFencedLockManagerIntegrationTest {
    @Container
    private static final RedisTestContainer REDIS = new RedisTestContainer();

    private LettuceConnectionFactory connectionFactory;

    @BeforeEach
    void setUp() {
        connectionFactory = new LettuceConnectionFactory(REDIS.getHost(), REDIS.getMappedPort(RedisTestContainer.REDIS_PORT));
        connectionFactory.afterPropertiesSet();
    }

    @AfterEach
    void tearDown() {
        connectionFactory.destroy();
    }

    @Test
    void acquiresRenewsAndReleasesWithMonotonicTokens() {
        String resource = "core-integration:" + UUID.randomUUID();
        try (RedisFencedLockManager manager = manager()) {
            FencedLock first = manager.acquire(resource, Duration.ofSeconds(5));

            assertEquals(1L, first.token());
            assertEquals(resource, first.tokenInfo().resource());
            assertTrue(first.isHeld());
            assertEquals(FailureReason.CONTENDED,
                    manager.tryAcquireResult(resource, Duration.ZERO, Duration.ofSeconds(5)).reason());

            first.renew();
            assertTrue(first.isHeld());
            first.close();
            assertFalse(first.isHeld());

            try (FencedLock second = manager.acquire(resource, Duration.ofSeconds(5))) {
                assertEquals(2L, second.token());
                assertTrue(second.isHeld());
            }
        }
    }

    @Test
    void expiredOwnerCannotChangeOrReleaseItsSuccessor() throws InterruptedException {
        String resource = "expired-owner:" + UUID.randomUUID();
        try (RedisFencedLockManager manager = manager()) {
            FencedLock stale = manager.acquire(resource, Duration.ofMillis(150));
            Thread.sleep(300);

            try (FencedLock successor = manager.acquire(resource, Duration.ofSeconds(5))) {
                assertEquals(2L, successor.token());
                assertThrows(LockLostException.class, stale::renew);

                stale.close();
                assertTrue(successor.isHeld());
            }
        }
    }

    private RedisFencedLockManager manager() {
        LockManagerConfig config = new LockManagerConfig("core-integration", Duration.ofSeconds(5), false,
                Duration.ofSeconds(1), Duration.ofMillis(10));
        return new RedisFencedLockManager(new SpringDataRedisFunctionExecutor(connectionFactory), config);
    }
}