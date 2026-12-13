# ApplicationSurvey

Package `com.davidparry.factory.domain.design`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/design/ApplicationSurvey.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/design/ApplicationSurvey.java).

## The type

What a tree already declares, read from its build files. The technical design copies this and may leave a choice open only when the tree does not already settle it.

Public surface:

- `ApplicationSurvey(String name, String language, String build, String toolchain, List<String> dependencies, List<String> entryPoints, boolean recognized)`
- `String text()`: The text the design model and the input screen read.
- `boolean settles(String question, String first, String second)`: Whether `question` is already answered by this tree, or either option is a name the tree already declares.

## Training

1. What is `ApplicationSurvey` responsible for?
2. Which methods does `ApplicationSurvey` expose?
3. Which project types use `ApplicationSurvey`?

### Answers

1. What a tree already declares, read from its build files.
2. `text`, `settles`.
3. [ApplicationRead](ApplicationRead.md), [ApplicationSources](../../adapter/readiness/ApplicationSources.md) and [TechnicalDesignGuard](TechnicalDesignGuard.md).
