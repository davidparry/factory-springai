# Refiner

Package `com.davidparry.factory.specmcp.rules`. Source: [factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/rules/Refiner.java](../../../../factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/rules/Refiner.java).

## The type

Wording review of one requirement, a rung above validation: the validator decides whether the spec is usable, the refiner says how well it is written. Every finding is deterministic, so rewording until there are none converges.

Public surface:

- `static List<String> review(Requirement requirement)`: Every finding on `requirement`'s wording, empty when it reads clean.

## Training

1. What is `Refiner` responsible for?
2. Which methods does `Refiner` expose?
3. What does the test `aStoryNeedsItsActorAndItsWhyInPlainWords` cover?

### Answers

1. Wording review of one requirement, a rung above validation: the validator decides whether the spec is usable, the refiner says how well it is written.
2. `review`.
3. `aStoryNeedsItsActorAndItsWhyInPlainWords` in [factory-spec-mcp/src/test/java/com/davidparry/factory/specmcp/rules/RefinerTest.java](../../../../factory-spec-mcp/src/test/java/com/davidparry/factory/specmcp/rules/RefinerTest.java) is the first test of `Refiner`. It exercises the behavior named by that method: a story needs its actor and its why in plain words. Other tests in that file: `aCriterionHasOneWhenAConcreteOutcomeAndNoVagueWords`, `criteriaNeedAnEdgeCaseBesideTheHappyPath`.
