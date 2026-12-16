# FitsApplication

Package `com.davidparry.factory.domain.design`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/design/FitsApplication.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/design/FitsApplication.java).

## The type

A technical design that copies the run's application survey and cites only requirement ids the component draft cites, as `TechnicalDesignGuard` decides. The validator is registered by the adapter that knows the run.

Annotations: `@Documented`, `@Constraint(validatedBy = {})`, `@Target(ElementType.TYPE)`, `@Retention(RetentionPolicy.RUNTIME)`.

Public surface:

- `String message() default "the technical design copies the application survey and cites the component draft"`
- `Class<?>[] groups() default {}`
- `Class<? extends Payload>[] payload() default {}`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Jakarta Validation.** The constraint annotations and ConstraintValidators on the design records. Embabel validates a bound reply against them and asks the model again with the violations, which is how a draft that cites no requirement, or a plan that misses one, is retried. `FitsApplication.payload` uses `Payload`.

## Training

1. What is `FitsApplication` responsible for?
2. Which elements does `FitsApplication` take?
3. Which project types use `FitsApplication`?

### Answers

1. A technical design that copies the run's application survey and cites only requirement ids the component draft cites, as `TechnicalDesignGuard` decides.
2. `message`, `groups`, `payload`.
3. [DesignChecks](../../adapter/pass/DesignChecks.md) and [TechnicalDesign](TechnicalDesign.md).
