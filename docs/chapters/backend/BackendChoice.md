# BackendChoice

Package `com.davidparry.factory.backend`. Source: [factory-core/src/main/java/com/davidparry/factory/backend/BackendChoice.java](../../../factory-core/src/main/java/com/davidparry/factory/backend/BackendChoice.java).

## The type

The backends selected for one component and the setting that selected them.

Public surface:

- `BackendChoice(BackendComponent component, List<String> backends, String source)`
- `String DEFAULT = "default"`: The `source()` of a choice no setting made.
- `String backend()`: The one backend of a component that takes one.
- `boolean matches(String condition)`: Whether `condition` holds: a backend name matches when it is selected, and `!name` when it is not.

## Training

1. What is `BackendChoice` responsible for?
2. Which methods does `BackendChoice` expose?
3. Which project types use `BackendChoice`?

### Answers

1. The backends selected for one component and the setting that selected them.
2. `backend`, `matches`.
3. [BackendCheck](BackendCheck.md), [BackendInfoContributor](BackendInfoContributor.md), [BackendSelection](BackendSelection.md) and [OnBackendCondition](OnBackendCondition.md).
