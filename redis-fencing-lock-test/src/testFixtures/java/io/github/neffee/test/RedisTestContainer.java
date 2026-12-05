package io.github.neffee.test;

import org.testcontainers.containers.GenericContainer;
import org.testcontainers.utility.DockerImageName;

public final class RedisTestContainer extends GenericContainer<RedisTestContainer> {
    public static final int REDIS_PORT = 6379;

    public RedisTestContainer() {
        super(DockerImageName.parse("redis:7.4-alpine"));
        withExposedPorts(REDIS_PORT);
    }
}