package com.davidparry.factory.domain.design;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

/**
 * A technical design that copies the run's application survey and cites only requirement ids the
 * component draft cites, as {@link TechnicalDesignGuard} decides. The validator is registered by
 * the adapter that knows the run.
 */
@Documented
@Constraint(validatedBy = {})
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface FitsApplication {

    String message() default "the technical design copies the application survey and cites the component draft";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
