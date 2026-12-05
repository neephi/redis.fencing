package io.github.neephi.spring;

import io.github.neephi.AcquisitionResult;
import io.github.neephi.FencedLockManager;
import org.junit.jupiter.api.Test;
import org.springframework.aop.aspectj.annotation.AspectJProxyFactory;

import java.time.Duration;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FencedLockAspectTest {
    @Test
    void injectsFencingTokenIntoConfiguredMethodParameterAndReleasesLock() {
        TestLockManager lockManager = new TestLockManager(42L);
        AnnotatedService service = proxy(lockManager);

        assertEquals(42L, service.process("customer-123", 0L));
        assertEquals("customer:customer-123", lockManager.resource);
        assertTrue(lockManager.lock.closed);
    }

    @Test
    void rejectsUnsupportedTokenParameterTypeBeforeAcquiringLock() {
        TestLockManager lockManager = new TestLockManager(42L);
        AnnotatedService service = proxy(lockManager);

        assertThrows(IllegalArgumentException.class, () -> service.invalidTokenType("customer-123", "ignored"));
        assertNull(lockManager.resource);
    }

    @Test
    void leavesArgumentsUnchangedWhenTokenParameterIsNotConfigured() {
        TestLockManager lockManager = new TestLockManager(42L);
        AnnotatedService service = proxy(lockManager);

        assertEquals("customer-123", service.withoutToken("customer-123"));
        assertTrue(lockManager.lock.closed);
    }

    private static AnnotatedService proxy(TestLockManager lockManager) {
        AspectJProxyFactory proxyFactory = new AspectJProxyFactory(new AnnotatedService());
        proxyFactory.addAspect(new FencedLockAspect(lockManager));
        return proxyFactory.getProxy();
    }

    static class AnnotatedService {
        @FencedLock(value = "customer:#customerId", tokenParameterIndex = 1)
        public long process(String customerId, long fencingToken) {
            return fencingToken;
        }

        @FencedLock(value = "customer:#customerId", tokenParameterIndex = 1)
        public String invalidTokenType(String customerId, String fencingToken) {
            return fencingToken;
        }

        @FencedLock("customer:#customerId")
        public String withoutToken(String customerId) {
            return customerId;
        }
    }

    private static final class TestLockManager implements FencedLockManager {
        private final TestLock lock;
        private String resource;

        private TestLockManager(long token) {
            lock = new TestLock(token);
        }

        @Override
        public io.github.neephi.FencedLock acquire(String resource) {
            this.resource = resource;
            return lock;
        }

        @Override
        public io.github.neephi.FencedLock acquire(String resource, Duration lease) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Optional<io.github.neephi.FencedLock> tryAcquire(String resource, Duration waitTime, Duration lease) {
            throw new UnsupportedOperationException();
        }

        @Override
        public AcquisitionResult tryAcquireResult(String resource, Duration waitTime, Duration lease) {
            throw new UnsupportedOperationException();
        }
    }

    private static final class TestLock implements io.github.neephi.FencedLock {
        private final long token;
        private boolean closed;

        private TestLock(long token) {
            this.token = token;
        }

        @Override
        public String resource() {
            return "resource";
        }

        @Override
        public String ownerId() {
            return "test-owner";
        }

        @Override
        public long token() {
            return token;
        }

        @Override
        public io.github.neephi.FencingToken tokenInfo() {
            throw new UnsupportedOperationException();
        }

        @Override
        public java.time.Instant expiresAt() {
            throw new UnsupportedOperationException();
        }

        @Override
        public boolean isHeld() {
            return !closed;
        }

        @Override
        public void renew() {
            throw new UnsupportedOperationException();
        }

        @Override
        public void close() {
            closed = true;
        }
    }
}