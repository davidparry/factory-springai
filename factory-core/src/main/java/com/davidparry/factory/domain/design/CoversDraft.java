package com.davidparry.factory.domain.design;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

/**
 * A traceability report that covers exactly the requirement ids the run's component draft cites, as
 * {@link TraceabilityGuard} decides. The validator is registered by the adapter that knows the run.
 */
@Documented
@Constraint(validatedBy = {})
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface CoversDraft {

    String message() default "the report covers exactly the requirement ids the component draft cites";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
