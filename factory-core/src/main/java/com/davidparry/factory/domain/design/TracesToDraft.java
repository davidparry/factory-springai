package com.davidparry.factory.domain.design;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

/**
 * A task plan every task of which cites a requirement id the run's component draft cites, as
 * {@link TaskPlanGuard} decides. The validator is registered by the adapter that knows the run.
 */
@Documented
@Constraint(validatedBy = {})
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface TracesToDraft {

    String message() default "every task cites a requirement id the component draft cites";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
