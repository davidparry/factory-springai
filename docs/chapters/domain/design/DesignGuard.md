# DesignGuard

Package `com.davidparry.factory.domain.design`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/design/DesignGuard.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/design/DesignGuard.java).

## The type

What makes a component draft usable: at least one component, and every component citing at least one requirement id that appears in the requirements text.

Public surface:

- `static Optional<String> problem(ComponentDraft draft, String requirements)`: Why `draft` is not usable against `requirements`, or empty when it is.

## Training

1. What is `DesignGuard` responsible for?
2. Which methods does `DesignGuard` expose?
3. What does the test `aDraftNeedsAComponentAndEachComponentCitesARequirement` cover?

### Answers

1. What makes a component draft usable: at least one component, and every component citing at least one requirement id that appears in the requirements text.
2. `problem`.
3. `aDraftNeedsAComponentAndEachComponentCitesARequirement` in [factory-core/src/test/java/com/davidparry/factory/domain/design/DesignGuardTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/design/DesignGuardTest.java) is the first test of `DesignGuard`. It exercises the behavior named by that method: a draft needs a component and each component cites a requirement. Other tests in that file: `withoutRequirementsAnyCitationPasses`, `everyCitedIdMustAppearInTheRequirements`, `aDraftIsRequired`.
