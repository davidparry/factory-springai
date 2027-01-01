# OptionNames

Package `com.davidparry.factory.adapter.graph`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/graph/OptionNames.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/graph/OptionNames.java).

## The type

Reads a reviewer's option name as the option id. A score or finding that names a component id or name belonging to exactly one option is read as that option.

Package-private and protected members:

- `static OptionScores aligned(ComponentDraft draft, OptionScores scores)`
- `static SecurityReview aligned(ComponentDraft draft, SecurityReview review)`
- `static String resolve(ComponentDraft draft, String named)`

## Training

1. What is `OptionNames` responsible for?
2. Which package-private or protected methods does `OptionNames` declare?
3. Which project types use `OptionNames`?

### Answers

1. Reads a reviewer's option name as the option id.
2. `aligned`, `resolve`.
3. [AssuranceSteps](AssuranceSteps.md).
