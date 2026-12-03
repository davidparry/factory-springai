# TracesToDraft

Package `com.davidparry.factory.domain.design`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/design/TracesToDraft.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/design/TracesToDraft.java).

## The type

A task plan every task of which cites a requirement id the run's component draft cites, as `TaskPlanGuard` decides. The validator is registered by the adapter that knows the run.

Annotations: `@Documented`, `@Constraint(validatedBy = {})`, `@Target(ElementType.TYPE)`, `@Retention(RetentionPolicy.RUNTIME)`.

Public surface:

- `String message() default "every task cites a requirement id the component draft cites"`
- `Class<?>[] groups() default {}`
- `Class<? extends Payload>[] payload() default {}`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Jakarta Validation.** The constraint annotations and ConstraintValidators on the design records. Embabel validates a bound reply against them and asks the model again with the violations, which is how a draft that cites no requirement, or a plan that misses one, is retried. `TracesToDraft.payload` uses `Payload`.

## Training

1. What is `TracesToDraft` responsible for?
2. Which elements does `TracesToDraft` take?
3. Which project types use `TracesToDraft`?

### Answers

1. A task plan every task of which cites a requirement id the run's component draft cites, as `TaskPlanGuard` decides.
2. `message`, `groups`, `payload`.
3. [DesignChecks](../../adapter/pass/DesignChecks.md), [StepFailures](../../adapter/pass/StepFailures.md) and [TaskPlan](TaskPlan.md).
