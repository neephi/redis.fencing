package io.github.neephi.spring;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/** Configuration properties for the Redis fencing lock starter. */
@ConfigurationProperties("redis-fencing-lock")
public class RedisFencingLockProperties {
    private String ownerId = "fencing-lock";
    private Duration defaultLease = Duration.ofSeconds(30);
    private boolean watchdogEnabled;
    private Duration watchdogInterval = Duration.ofSeconds(10);
    private Duration retryInterval = Duration.ofMillis(100);
    private boolean annotationEnabled;

    /** @return the prefix used to identify lock owners */
    public String getOwnerId() {
        return ownerId;
    }

    /** @param ownerId prefix used to identify lock owners */
    public void setOwnerId(String ownerId) {
        this.ownerId = ownerId;
    }

    /** @return the default lease duration for acquired locks */
    public Duration getDefaultLease() {
        return defaultLease;
    }

    /** @param defaultLease default lease duration for acquired locks */
    public void setDefaultLease(Duration defaultLease) {
        this.defaultLease = defaultLease;
    }

    /** @return whether automatic lease renewal is enabled */
    public boolean isWatchdogEnabled() {
        return watchdogEnabled;
    }

    /** @param watchdogEnabled whether automatic lease renewal is enabled */
    public void setWatchdogEnabled(boolean watchdogEnabled) {
        this.watchdogEnabled = watchdogEnabled;
    }

    /** @return the time between automatic lease renewal passes */
    public Duration getWatchdogInterval() {
        return watchdogInterval;
    }

    /** @param watchdogInterval time between automatic lease renewal passes */
    public void setWatchdogInterval(Duration watchdogInterval) {
        this.watchdogInterval = watchdogInterval;
    }

    /** @return the delay between lock acquisition attempts */
    public Duration getRetryInterval() {
        return retryInterval;
    }

    /** @param retryInterval delay between lock acquisition attempts */
    public void setRetryInterval(Duration retryInterval) {
        this.retryInterval = retryInterval;
    }

    /** @return whether the {@link FencedLock} annotation aspect is enabled */
    public boolean isAnnotationEnabled() {
        return annotationEnabled;
    }

    /** @param annotationEnabled whether the {@link FencedLock} annotation aspect is enabled */
    public void setAnnotationEnabled(boolean annotationEnabled) {
        this.annotationEnabled = annotationEnabled;
    }
}