# Redis Fencing Lock

Redis Fencing Lock provides Redis 7+ distributed locks and monotonically increasing fencing tokens. It manages acquisition, lease renewal, ownership checks, and release; applications remain responsible for validating and applying the token to their protected resource.

## Modules

- `redis-fencing-lock-core`: Java API, Redis Functions, token metadata, and optional lease watchdog.
- `redis-fencing-lock-spring`: Spring Data Redis executor, Boot auto-configuration, and opt-in `@FencedLock` aspect.
- `redis-fencing-lock-starter`: Spring Boot starter dependencies.
- `redis-fencing-lock-test`: core behavior tests.

The Gradle publications use Maven coordinates under `io.github.neephi` and the matching artifact IDs. The starter can be added to a Maven application after the artifacts are published to its configured repository:

```xml
<dependency>
    <groupId>io.github.neephi</groupId>
    <artifactId>redis-fencing-lock-starter</artifactId>
    <version>1.0.5</version>
</dependency>
```

Project repository: <https://github.com/neephi/redis.fencing> (SSH: `git@github.com:neephi/redis.fencing.git`). The project is licensed under Apache-2.0; see `LICENSE`. Published versions are immutable, so release fixes with a new version rather than reusing an existing one.

See [`RELEASING.md`](RELEASING.md) for the tagged release process and required GitHub Actions secrets.

## Spring Boot

The starter creates a `FencedLockManager` when a `RedisConnectionFactory` is available. Defaults are a 30-second lease, no watchdog, and a 100-millisecond acquisition retry interval.

```yaml
redis-fencing-lock:
  owner-id: ${HOSTNAME:fencing-lock}
  default-lease: 30s
  watchdog-enabled: true
  watchdog-interval: 10s
```

The watchdog interval must be shorter than each acquired lease. Redis Function `fencing` is loaded at startup only if it is not already present; the Redis server must support Redis Functions (Redis 7 or later).

## Java and Kotlin

```java
try (var lock = manager.acquire("customer:123", Duration.ofSeconds(30))) {
    long fencingToken = lock.token();
    // Validate/use the token in the protected system.
}
```

```kotlin
manager.acquire("customer:123").use { lock ->
    val fencingToken = lock.token()
    // Validate/use the token in the protected system.
}
```

`tryAcquire` returns `Optional<FencedLock>`; `tryAcquireResult` additionally reports `CONTENDED`, `WAIT_TIMEOUT`, or `INTERRUPTED`. `FencedLock.isHeld()` checks the current Redis owner, and `tokenInfo()` provides the token, owner, resource, and issue time.

## Annotation (optional)

Enable the optional Spring aspect with this configuration:

```yaml
redis-fencing-lock:
  annotation-enabled: true
```

Then annotate a Spring-managed method. Resource variables can use the shorthand shown here or standard SpEL template syntax (`#{#customerId}`). To pass the acquired fencing token to the method, set `tokenParameterIndex` to the zero-based index of a `long` or `Long` parameter:

```java
import io.github.neephi.spring.FencedLock;

@FencedLock(value = "customer:#customerId", tokenParameterIndex = 1)
public void process(Long customerId, long fencingToken) {
    // Apply the token when writing to the protected resource.
}
```

The default `tokenParameterIndex` is `-1`, which preserves method arguments unchanged. Like other Spring AOP annotations, this applies when the method is invoked through the Spring proxy; self-invocation within the same bean does not trigger the aspect. Use `FencedLockManager` directly when application logic needs the full token metadata or lock-management operations.

Resources must be non-blank and cannot contain `{` or `}`. Redis keys use `lock:{resource}` and `token:{resource}` so both keys share one Redis Cluster hash slot.