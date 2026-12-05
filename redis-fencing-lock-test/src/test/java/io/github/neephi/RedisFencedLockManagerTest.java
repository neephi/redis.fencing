package io.github.neephi;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RedisFencedLockManagerTest {
    @Test
    void acquiresMonotonicTokensAndReleasesOnlyItsOwnLock() {
        FakeExecutor executor = new FakeExecutor();
        try (RedisFencedLockManager manager = new RedisFencedLockManager(executor, LockManagerConfig.defaults())) {
            FencedLock first = manager.acquire("customer:123", Duration.ofSeconds(30));
            assertEquals(1, first.token());
            assertTrue(first.isHeld());
            assertEquals("customer:123", first.tokenInfo().resource());

            AcquisitionResult contended = manager.tryAcquireResult("customer:123", Duration.ZERO, Duration.ofSeconds(5));
            assertFalse(contended.acquired());
            assertEquals(FailureReason.CONTENDED, contended.reason());
            AcquisitionResult timedOut = manager.tryAcquireResult("customer:123", Duration.ofMillis(10), Duration.ofSeconds(5));
            assertFalse(timedOut.acquired());
            assertEquals(FailureReason.WAIT_TIMEOUT, timedOut.reason());

            first.close();
            FencedLock second = manager.acquire("customer:123", Duration.ofSeconds(30));
            assertEquals(2, second.token());
            second.renew();
            assertTrue(second.isHeld());
            second.close();
            assertFalse(second.isHeld());
        }
    }

    @Test
    void staleOwnerCannotRenewOrReleaseAReplacementLock() {
        FakeExecutor executor = new FakeExecutor();
        try (RedisFencedLockManager manager = new RedisFencedLockManager(executor, LockManagerConfig.defaults())) {
            FencedLock stale = manager.acquire("customer:456", Duration.ofSeconds(30));
            String key = RedisKeys.lockKey("customer:456");
            executor.owners.put(key, "replacement-owner");

            assertThrows(LockLostException.class, stale::renew);
            stale.close();

            assertFalse(stale.isHeld());
            assertEquals("replacement-owner", executor.owners.get(key));
        }
    }

    @Test
    void keysShareAClusterHashTagAndRejectAmbiguousResources() {
        assertEquals("lock:{customer:123}", RedisKeys.lockKey("customer:123"));
        assertEquals("token:{customer:123}", RedisKeys.tokenKey("customer:123"));
        assertThrows(IllegalArgumentException.class, () -> RedisKeys.lockKey("customer:{123}"));
    }

    private static final class FakeExecutor implements RedisFunctionExecutor {
        private final Map<String, String> owners = new HashMap<>();
        private final Map<String, Long> tokens = new HashMap<>();

        @Override
        public Set<String> functionLibraries() {
            return Set.of(RedisFunctionInitializer.LIBRARY_NAME);
        }

        @Override
        public void loadFunctionLibrary(String source) {
            throw new AssertionError("Existing function should not be reloaded");
        }

        @Override
        public Object callFunction(String functionName, List<String> keys, String... arguments) {
            String lockKey = keys.get(0);
            String owner = arguments[0];
            return switch (functionName) {
                case "fencing_acquire" -> {
                    if (owners.containsKey(lockKey)) {
                        yield List.of(0L, 0L);
                    }
                    owners.put(lockKey, owner);
                    long token = tokens.merge(keys.get(1), 1L, Long::sum);
                    yield List.of(1L, token);
                }
                case "fencing_is_held" -> owners.get(lockKey) != null && owners.get(lockKey).equals(owner) ? 1L : 0L;
                case "fencing_renew" -> owners.get(lockKey) != null && owners.get(lockKey).equals(owner) ? 1L : 0L;
                case "fencing_release" -> {
                    if (owner.equals(owners.get(lockKey))) {
                        owners.remove(lockKey);
                        yield 1L;
                    }
                    yield 0L;
                }
                default -> throw new IllegalArgumentException("Unknown function " + functionName);
            };
        }
    }
}