# CoversDraft

Package `com.davidparry.factory.domain.design`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/design/CoversDraft.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/design/CoversDraft.java).

## The type

A traceability report that covers exactly the requirement ids the run's component draft cites, as `TraceabilityGuard` decides. The validator is registered by the adapter that knows the run.

Annotations: `@Documented`, `@Constraint(validatedBy = {})`, `@Target(ElementType.TYPE)`, `@Retention(RetentionPolicy.RUNTIME)`.

Public surface:

- `String message() default "the report covers exactly the requirement ids the component draft cites"`
- `Class<?>[] groups() default {}`
- `Class<? extends Payload>[] payload() default {}`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Jakarta Validation.** The constraint annotations and ConstraintValidators on the design records. Embabel validates a bound reply against them and asks the model again with the violations, which is how a draft that cites no requirement, or a plan that misses one, is retried. `CoversDraft.payload` uses `Payload`.

## Training

1. What is `CoversDraft` responsible for?
2. Which elements does `CoversDraft` take?
3. Which project types use `CoversDraft`?

### Answers

1. A traceability report that covers exactly the requirement ids the run's component draft cites, as `TraceabilityGuard` decides.
2. `message`, `groups`, `payload`.
3. [DesignChecks](../../adapter/pass/DesignChecks.md), [StepFailures](../../adapter/pass/StepFailures.md) and [TraceabilityReport](TraceabilityReport.md).
