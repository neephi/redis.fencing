package io.github.neephi;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

/** Implements fenced lock operations with Redis Functions and optionally renews active leases automatically. */
public final class RedisFencedLockManager implements FencedLockManager, AutoCloseable {
    private final RedisFunctionExecutor executor;
    private final LockManagerConfig config;
    private final Set<RedisFencedLock> activeLocks = ConcurrentHashMap.newKeySet();
    private final ScheduledExecutorService watchdog;
    private final AtomicBoolean closed = new AtomicBoolean();

    /**
     * Creates a manager, loading the packaged Redis Function library when necessary.
     *
     * @param executor adapter used to execute Redis Functions
     * @param config lock and watchdog configuration
     */
    public RedisFencedLockManager(RedisFunctionExecutor executor, LockManagerConfig config) {
        this.executor = Objects.requireNonNull(executor, "executor");
        this.config = Objects.requireNonNull(config, "config");
        RedisFunctionInitializer.initialize(executor);
        if (config.watchdogEnabled()) {
            watchdog = Executors.newSingleThreadScheduledExecutor(task -> {
                Thread thread = new Thread(task, "redis-fencing-lock-watchdog");
                thread.setDaemon(true);
                return thread;
            });
            watchdog.scheduleAtFixedRate(this::renewActiveLocks,
                    config.watchdogInterval().toMillis(), config.watchdogInterval().toMillis(), TimeUnit.MILLISECONDS);
        } else {
            watchdog = null;
        }
    }

    @Override
    public FencedLock acquire(String resource) {
        return acquire(resource, config.defaultLease());
    }

    @Override
    public FencedLock acquire(String resource, Duration lease) {
        validateResource(resource);
        long leaseMillis = leaseMillis(lease);
        ensureOpen();
        while (true) {
            Optional<FencedLock> acquired = acquireOnce(resource, lease, leaseMillis);
            if (acquired.isPresent()) {
                return acquired.get();
            }
            try {
                sleep(config.retryInterval());
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                throw new LockAcquisitionException("Interrupted while waiting to acquire lock for " + resource, exception);
            }
            ensureOpen();
        }
    }

    @Override
    public Optional<FencedLock> tryAcquire(String resource, Duration waitTime, Duration lease) {
        return Optional.ofNullable(tryAcquireResult(resource, waitTime, lease).lock());
    }

    @Override
    public AcquisitionResult tryAcquireResult(String resource, Duration waitTime, Duration lease) {
        validateResource(resource);
        long leaseMillis = leaseMillis(lease);
        long waitNanos = waitNanos(waitTime);
        ensureOpen();

        long startedAt = System.nanoTime();
        while (true) {
            Optional<FencedLock> acquired = acquireOnce(resource, lease, leaseMillis);
            if (acquired.isPresent()) {
                return AcquisitionResult.acquired(acquired.get());
            }
            long elapsed = System.nanoTime() - startedAt;
            if (elapsed >= waitNanos) {
                return AcquisitionResult.failed(waitNanos == 0 ? FailureReason.CONTENDED : FailureReason.WAIT_TIMEOUT);
            }
            long remaining = waitNanos - elapsed;
            try {
                sleepNanos(Math.min(durationNanos(config.retryInterval()), remaining));
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                return AcquisitionResult.failed(FailureReason.INTERRUPTED);
            }
            ensureOpen();
        }
    }

    private Optional<FencedLock> acquireOnce(String resource, Duration lease, long leaseMillis) {
        if (config.watchdogEnabled() && config.watchdogInterval().toMillis() >= leaseMillis) {
            throw new IllegalArgumentException("watchdogInterval must be shorter than the lock lease");
        }
        String ownerId = config.ownerId() + ":" + UUID.randomUUID();
        Object response = executor.callFunction("fencing_acquire",
                List.of(RedisKeys.lockKey(resource), RedisKeys.tokenKey(resource)), ownerId, Long.toString(leaseMillis));
        List<?> values = responseValues(response);
        if (number(values.get(0)) == 0) {
            return Optional.empty();
        }
        long token = number(values.get(1));
        Instant issuedAt = Instant.now();
        RedisFencedLock lock = new RedisFencedLock(this, executor, resource, ownerId, token,
                issuedAt, issuedAt.plusMillis(leaseMillis), leaseMillis);
        activeLocks.add(lock);
        if (closed.get()) {
            lock.close();
            throw new IllegalStateException("Lock manager is closed");
        }
        return Optional.of(lock);
    }

    private static List<?> responseValues(Object response) {
        if (response instanceof List<?> values && values.size() >= 2) {
            return values;
        }
        if (response instanceof Object[] values && values.length >= 2) {
            return List.of(values);
        }
        throw new IllegalStateException("Unexpected Redis acquire response: " + response);
    }

    static long number(Object value) {
        if (value instanceof Number number) {
            return number.longValue();
        }
        if (value instanceof byte[] bytes) {
            return Long.parseLong(new String(bytes, java.nio.charset.StandardCharsets.UTF_8));
        }
        return Long.parseLong(value.toString());
    }

    private void renewActiveLocks() {
        for (RedisFencedLock lock : activeLocks) {
            try {
                lock.renew();
            } catch (RuntimeException ignored) {
                // A failed renewal is retried on the next watchdog tick unless ownership was disproved.
            }
        }
    }

    void forget(RedisFencedLock lock) {
        activeLocks.remove(lock);
    }

    private void ensureOpen() {
        if (closed.get()) {
            throw new IllegalStateException("Lock manager is closed");
        }
    }

    private static void validateResource(String resource) {
        RedisKeys.lockKey(resource);
    }

    private static long leaseMillis(Duration lease) {
        Objects.requireNonNull(lease, "lease");
        if (lease.isNegative() || lease.isZero()) {
            throw new IllegalArgumentException("lease must be positive");
        }
        long millis;
        try {
            millis = lease.toMillis();
        } catch (ArithmeticException exception) {
            throw new IllegalArgumentException("lease is too large", exception);
        }
        if (millis < 1) {
            throw new IllegalArgumentException("lease must be at least one millisecond");
        }
        return millis;
    }

    private static long waitNanos(Duration waitTime) {
        Objects.requireNonNull(waitTime, "waitTime");
        if (waitTime.isNegative()) {
            throw new IllegalArgumentException("waitTime must not be negative");
        }
        return durationNanos(waitTime);
    }

    private static long durationNanos(Duration duration) {
        try {
            return duration.toNanos();
        } catch (ArithmeticException exception) {
            return Long.MAX_VALUE;
        }
    }

    private static void sleep(Duration duration) throws InterruptedException {
        sleepNanos(durationNanos(duration));
    }

    private static void sleepNanos(long nanos) throws InterruptedException {
        if (nanos <= 0) {
            return;
        }
        long millis = TimeUnit.NANOSECONDS.toMillis(nanos);
        int extraNanos = (int) (nanos - TimeUnit.MILLISECONDS.toNanos(millis));
        Thread.sleep(millis, extraNanos);
    }

    /** Stops the watchdog and releases locks currently tracked by this manager. */
    @Override
    public void close() {
        if (!closed.compareAndSet(false, true)) {
            return;
        }
        if (watchdog != null) {
            watchdog.shutdownNow();
        }
        for (RedisFencedLock lock : activeLocks) {
            try {
                lock.close();
            } catch (RuntimeException ignored) {
                // Continue releasing other active locks; their Redis leases expire if Redis is unavailable.
            }
        }
    }

    static final class RedisFencedLock implements FencedLock {
        private final RedisFencedLockManager manager;
        private final RedisFunctionExecutor executor;
        private final String resource;
        private final String ownerId;
        private final long token;
        private final FencingToken tokenInfo;
        private final long leaseMillis;
        private volatile Instant expiresAt;
        private volatile boolean held = true;

        private RedisFencedLock(RedisFencedLockManager manager, RedisFunctionExecutor executor,
                                String resource, String ownerId, long token, Instant issuedAt,
                                Instant expiresAt, long leaseMillis) {
            this.manager = manager;
            this.executor = executor;
            this.resource = resource;
            this.ownerId = ownerId;
            this.token = token;
            this.tokenInfo = new FencingToken(token, ownerId, resource, issuedAt);
            this.expiresAt = expiresAt;
            this.leaseMillis = leaseMillis;
        }

        @Override
        public String resource() {
            return resource;
        }

        @Override
        public String ownerId() {
            return ownerId;
        }

        @Override
        public long token() {
            return token;
        }

        @Override
        public FencingToken tokenInfo() {
            return tokenInfo;
        }

        @Override
        public Instant expiresAt() {
            return expiresAt;
        }

        @Override
        public synchronized boolean isHeld() {
            if (!held) {
                return false;
            }
            Object result = executor.callFunction("fencing_is_held", List.of(RedisKeys.lockKey(resource)), ownerId);
            held = number(result) == 1;
            if (!held) {
                manager.forget(this);
            }
            return held;
        }

        @Override
        public synchronized void renew() {
            if (!held) {
                throw new LockLostException("Lock is no longer held for " + resource);
            }
            Object result = executor.callFunction("fencing_renew", List.of(RedisKeys.lockKey(resource)),
                    ownerId, Long.toString(leaseMillis));
            if (number(result) != 1) {
                held = false;
                manager.forget(this);
                throw new LockLostException("Lock ownership was lost for " + resource);
            }
            expiresAt = Instant.now().plusMillis(leaseMillis);
        }

        @Override
        public synchronized void close() {
            if (!held) {
                manager.forget(this);
                return;
            }
            try {
                executor.callFunction("fencing_release", List.of(RedisKeys.lockKey(resource)), ownerId);
            } finally {
                held = false;
                manager.forget(this);
            }
        }
    }
}