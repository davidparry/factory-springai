package com.davidparry.factory.domain.design;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

/**
 * A component draft every component of which cites a requirement id the run's requirements hold,
 * as {@link DesignGuard} decides. The validator is registered by the adapter that knows the run.
 */
@Documented
@Constraint(validatedBy = {})
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface CitesRequirements {

    String message() default "every component cites a requirement id the requirements hold";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
