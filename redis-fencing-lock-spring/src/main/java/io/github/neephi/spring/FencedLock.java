package io.github.neephi.spring;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** Acquires a Redis fenced lock around a Spring-managed method invocation. */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface FencedLock {
    /**
     * @return resource name or a resource template; method parameters can be referenced by name
     */
    String value();

    /**
     * @return zero-based index of the {@code long} or {@link Long} method parameter that receives
     * the fencing token, or {@code -1} to leave method arguments unchanged
     */
    int tokenParameterIndex() default -1;
}