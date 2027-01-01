# ScenarioDraft

Package `com.davidparry.factory.domain.testing`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/testing/ScenarioDraft.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/testing/ScenarioDraft.java).

## The type

Structured output of the `tests.scenarios` agent: the feature files to write, each in a unit's features directory, and in each the scenarios that cover the acceptance criteria of the requirements this run wrote. Every scenario names its requirement and the criterion it covers by number, from 1, and the factory tags it with the requirement's id. The factory writes them through the spec server's `feature_create` and `scenario_add`, then validates the catalog.

Public surface:

- `ScenarioDraft(List<Feature> features)`
- `List<Placed> scenarios()`: Every scenario of the draft, with the feature it is in.

Nested record `ScenarioDraft.Feature`: A feature file: the checkout, the unit, its path from the checkout's root, and its name.

- `Feature(String repository, String unit, String path, String name, List<Scenario> scenarios)`

Nested record `ScenarioDraft.Scenario`: One scenario: the requirement and the number of the criterion it covers, its name, and its Gherkin steps.

- `Scenario(String requirementId, int criterion, String name, List<String> steps)`

Nested record `ScenarioDraft.Placed`: A scenario and the feature it is in.

- `Placed(Feature feature, Scenario scenario)`

## Training

1. What is `ScenarioDraft` responsible for?
2. Which methods does `ScenarioDraft` expose?
3. Which project types use `ScenarioDraft`?

### Answers

1. Structured output of the `tests.scenarios` agent: the feature files to write, each in a unit's features directory, and in each the scenarios that cover the acceptance criteria of the requirements this run wrote.
2. `scenarios`.
3. [AgentConfig](../../config/AgentConfig.md), [ArchitectureReviewGuard](ArchitectureReviewGuard.md), [CheckoutSessions](../../adapter/agent/CheckoutSessions.md), [CheckoutTesting](../../adapter/agent/CheckoutTesting.md), [DeliveryBrief](../delivery/DeliveryBrief.md), [FactoryRoute](../../adapter/graph/FactoryRoute.md), [ProjectCalls](../../adapter/readiness/ProjectCalls.md), [ProjectSessions](ProjectSessions.md) and 6 more.
