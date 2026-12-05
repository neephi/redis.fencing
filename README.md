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
    <version>1.0.6</version>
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

### Example: inventory reservation

Delegate the locked operation to a separate Spring bean so the call passes through the aspect proxy. The placeholder token is replaced with the token from Redis:

```java
import io.github.neephi.spring.FencedLock;
import org.springframework.stereotype.Component;
import org.springframework.stereotype.Service;

@Service
public class InventoryReservationService {
    private final LockedInventoryWriter writer;

    public InventoryReservationService(LockedInventoryWriter writer) {
        this.writer = writer;
    }

    public void reserve(String sku, int quantity) {
        writer.reserveUnderLock(sku, quantity, 0L);
    }
}

@Component
public class LockedInventoryWriter {
    private final InventoryRepository inventory;

    public LockedInventoryWriter(InventoryRepository inventory) {
        this.inventory = inventory;
    }

    @FencedLock(value = "inventory:#sku", tokenParameterIndex = 2)
    public void reserveUnderLock(String sku, int quantity, long fencingToken) {
        if (inventory.reserveIfTokenIsNewer(sku, quantity, fencingToken) != 1) {
            throw new IllegalStateException("Reservation was rejected");
        }
    }
}
```

The protected database must atomically record and compare the highest accepted token. For example, with `last_fencing_token` initialized to `0`, the repository can run:

```sql
UPDATE inventory
SET available_quantity = available_quantity - :quantity,
    last_fencing_token = :fencingToken
WHERE sku = :sku
  AND available_quantity >= :quantity
  AND last_fencing_token < :fencingToken;
```

If an older worker resumes after its lease expires, this condition rejects its write after a newer token has been accepted. The Redis lock alone cannot prevent stale writes; the protected resource must enforce the token check.

Resources must be non-blank and cannot contain `{` or `}`. Redis keys use `lock:{resource}` and `token:{resource}` so both keys share one Redis Cluster hash slot.