# CitesRequirements

Package `com.davidparry.factory.domain.design`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/design/CitesRequirements.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/design/CitesRequirements.java).

## The type

A component draft every component of which cites a requirement id the run's requirements hold, as `DesignGuard` decides. The validator is registered by the adapter that knows the run.

Annotations: `@Documented`, `@Constraint(validatedBy = {})`, `@Target(ElementType.TYPE)`, `@Retention(RetentionPolicy.RUNTIME)`.

Public surface:

- `String message() default "every component cites a requirement id the requirements hold"`
- `Class<?>[] groups() default {}`
- `Class<? extends Payload>[] payload() default {}`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Jakarta Validation.** The constraint annotations and ConstraintValidators on the design records. Embabel validates a bound reply against them and asks the model again with the violations, which is how a draft that cites no requirement, or a plan that misses one, is retried. `CitesRequirements.payload` uses `Payload`.

## Training

1. What is `CitesRequirements` responsible for?
2. Which elements does `CitesRequirements` take?
3. Which project types use `CitesRequirements`?

### Answers

1. A component draft every component of which cites a requirement id the run's requirements hold, as `DesignGuard` decides.
2. `message`, `groups`, `payload`.
3. [ComponentDraft](ComponentDraft.md) and [DesignChecks](../../adapter/pass/DesignChecks.md).
