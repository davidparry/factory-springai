# ComponentDraft

Package `com.davidparry.factory.domain.design`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/design/ComponentDraft.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/design/ComponentDraft.java).

## The type

Structured output of the design-components agent: each component names the requirement ids it covers. A draft whose components cite nothing, or cite an id the requirements do not hold, is refused, and the model is told why.

Annotations: `@CitesRequirements`.

Public surface:

- `ComponentDraft(List<Component> components, String rationale)`
- `List<String> names()`: The component names, in draft order.
- `Set<String> cited()`: Every requirement id a component cites, in draft order.
- `static ComponentDraft named(String rationale, String... names)`: A draft whose components are named and each cite `AC-1`.

Nested record `ComponentDraft.Component`: One component: its id, name and responsibility, and the acceptance-criterion ids, such as `AC-1`, it exists to satisfy.

- `Component(String id, String name, String responsibility, List<String> requirementIds)`

## Training

1. What is `ComponentDraft` responsible for?
2. Which methods does `ComponentDraft` expose?
3. What does the test `aComponentNeedsAnIdAndAName` cover?

### Answers

1. Structured output of the design-components agent: each component names the requirement ids it covers.
2. `names`, `cited`, `named`.
3. `aComponentNeedsAnIdAndAName` in [factory-core/src/test/java/com/davidparry/factory/domain/design/ComponentDraftTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/design/ComponentDraftTest.java) is the first test of `ComponentDraft`. It exercises the behavior named by that method: a component needs an id and a name. Other tests in that file: `whatADraftLeavesOutIsEmpty`.
