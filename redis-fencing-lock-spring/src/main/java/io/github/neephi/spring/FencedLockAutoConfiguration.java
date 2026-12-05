package io.github.neephi.spring;

import io.github.neephi.FencedLockManager;
import io.github.neephi.LockManagerConfig;
import io.github.neephi.RedisFencedLockManager;
import io.github.neephi.RedisFunctionExecutor;
import org.springframework.boot.autoconfigure.AutoConfigureAfter;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.EnableAspectJAutoProxy;
import org.springframework.boot.autoconfigure.data.redis.RedisAutoConfiguration;
import org.springframework.data.redis.connection.RedisConnectionFactory;

/** Configures the Redis executor, lock manager, and optional annotation aspect for Spring Boot applications. */
@AutoConfiguration
@AutoConfigureAfter(RedisAutoConfiguration.class)
@ConditionalOnClass(RedisConnectionFactory.class)
@EnableConfigurationProperties(RedisFencingLockProperties.class)
public class FencedLockAutoConfiguration {
    @Bean
    @ConditionalOnBean(RedisConnectionFactory.class)
    @ConditionalOnMissingBean(RedisFunctionExecutor.class)
    RedisFunctionExecutor redisFunctionExecutor(RedisConnectionFactory connectionFactory) {
        return new SpringDataRedisFunctionExecutor(connectionFactory);
    }

    @Bean(destroyMethod = "close")
    @ConditionalOnBean(RedisFunctionExecutor.class)
    @ConditionalOnMissingBean(FencedLockManager.class)
    RedisFencedLockManager fencedLockManager(RedisFunctionExecutor executor,
                                               RedisFencingLockProperties properties) {
        LockManagerConfig config = new LockManagerConfig(properties.getOwnerId(), properties.getDefaultLease(),
                properties.isWatchdogEnabled(), properties.getWatchdogInterval(), properties.getRetryInterval());
        return new RedisFencedLockManager(executor, config);
    }

    @Configuration(proxyBeanMethods = false)
    @ConditionalOnProperty(prefix = "redis-fencing-lock", name = "annotation-enabled", havingValue = "true")
    @EnableAspectJAutoProxy
    static class AnnotationConfiguration {
        @Bean
        @ConditionalOnBean(FencedLockManager.class)
        @ConditionalOnMissingBean
        FencedLockAspect fencedLockAspect(FencedLockManager lockManager) {
            return new FencedLockAspect(lockManager);
        }
    }
}