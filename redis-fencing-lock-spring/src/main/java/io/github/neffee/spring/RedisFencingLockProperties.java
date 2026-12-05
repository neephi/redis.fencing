package io.github.neffee.spring;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties("redis-fencing-lock")
public class RedisFencingLockProperties {
    private String ownerId = "fencing-lock";
    private Duration defaultLease = Duration.ofSeconds(30);
    private boolean watchdogEnabled;
    private Duration watchdogInterval = Duration.ofSeconds(10);
    private Duration retryInterval = Duration.ofMillis(100);
    private boolean annotationEnabled;

    public String getOwnerId() {
        return ownerId;
    }

    public void setOwnerId(String ownerId) {
        this.ownerId = ownerId;
    }

    public Duration getDefaultLease() {
        return defaultLease;
    }

    public void setDefaultLease(Duration defaultLease) {
        this.defaultLease = defaultLease;
    }

    public boolean isWatchdogEnabled() {
        return watchdogEnabled;
    }

    public void setWatchdogEnabled(boolean watchdogEnabled) {
        this.watchdogEnabled = watchdogEnabled;
    }

    public Duration getWatchdogInterval() {
        return watchdogInterval;
    }

    public void setWatchdogInterval(Duration watchdogInterval) {
        this.watchdogInterval = watchdogInterval;
    }

    public Duration getRetryInterval() {
        return retryInterval;
    }

    public void setRetryInterval(Duration retryInterval) {
        this.retryInterval = retryInterval;
    }

    public boolean isAnnotationEnabled() {
        return annotationEnabled;
    }

    public void setAnnotationEnabled(boolean annotationEnabled) {
        this.annotationEnabled = annotationEnabled;
    }
}