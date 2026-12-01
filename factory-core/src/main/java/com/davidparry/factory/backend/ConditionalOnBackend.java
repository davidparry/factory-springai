package com.davidparry.factory.backend;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import org.springframework.context.annotation.Conditional;

/**
 * Builds a bean or reads a configuration only when a component uses one of the named backends.
 * {@code !name} matches every backend but {@code name}, so core can pair
 * {@code @ConditionalOnBackend(component = SPEND, value = "memory")} with {@code "!memory"} and
 * build exactly one of the two. Without a component, any component using a named backend matches,
 * which suits a module's auto-configuration class.
 */
@Target({ ElementType.TYPE, ElementType.METHOD })
@Retention(RetentionPolicy.RUNTIME)
@Documented
@Conditional(OnBackendCondition.class)
public @interface ConditionalOnBackend {

    /** Backend names, or {@code !name} for any backend but that one; one match is enough. */
    String[] value();

    /** The components to check; empty means every component, and then negations are refused. */
    BackendComponent[] component() default {};
}
