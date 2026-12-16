# ApplicationSurvey

Package `com.davidparry.factory.domain.design`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/design/ApplicationSurvey.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/design/ApplicationSurvey.java).

## The type

What a run's application tree already declares, read from its build manifests before a model writes a technical design. The text is what the input screen reads. `present()` is the sentence a technical design has to copy.

Public surface:

- `ApplicationSurvey(String name, String language, String build, String toolchain, List<String> dependencies, List<String> entryPoints, String description)`
- `String present()`: The sentence the technical design copies: the build, the name, the language and what is declared.
- `String text()`: The survey as the screen and the prompt read it, including a manifest description when one was written.
- `boolean settled(String option)`: Names the survey already settled, compared without regard to letter case.

## Training

1. What is `ApplicationSurvey` responsible for?
2. Which methods does `ApplicationSurvey` expose?
3. Which project types use `ApplicationSurvey`?

### Answers

1. What a run's application tree already declares, read from its build manifests before a model writes a technical design.
2. `present`, `text`, `settled`.
3. [ApplicationSources](../../adapter/pass/ApplicationSources.md), [BoardTools](../../adapter/tools/BoardTools.md), [DesignChecks](../../adapter/pass/DesignChecks.md), [PassSteps](../../adapter/pass/PassSteps.md) and [TechnicalDesignGuard](TechnicalDesignGuard.md).
