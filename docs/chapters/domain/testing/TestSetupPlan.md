# TestSetupPlan

Package `com.davidparry.factory.domain.testing`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/testing/TestSetupPlan.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/testing/TestSetupPlan.java).

## The type

Structured output of the `tests.setup` agent: for each unit with a gap, the recipe that closes it, as `project_inspect` offered, with the options the recipe takes. The factory applies each choice through the spec server's `test_setup_apply`, inspects the unit again and rebuilds it. A unit that already runs JUnit and Cucumber needs no choice; when none has a gap, the factory records an empty plan without calling a model.

Public surface:

- `TestSetupPlan(List<Choice> choices)`
- `static TestSetupPlan none()`: Nothing to set up.

Nested record `TestSetupPlan.Choice`: One recipe for one unit.

- `Choice(String repository, String unit, String recipe, Boolean spring, String glue, String reason)`

## Training

1. What is `TestSetupPlan` responsible for?
2. Which methods does `TestSetupPlan` expose?
3. Which project types use `TestSetupPlan`?

### Answers

1. Structured output of the `tests.setup` agent: for each unit with a gap, the recipe that closes it, as `project_inspect` offered, with the options the recipe takes.
2. `none`.
3. [AgentConfig](../../config/AgentConfig.md), [CheckoutSessions](../../adapter/agent/CheckoutSessions.md), [CheckoutTesting](../../adapter/agent/CheckoutTesting.md), [FactoryRoute](../../adapter/graph/FactoryRoute.md), [ProjectCalls](../../adapter/readiness/ProjectCalls.md), [ProjectSessions](ProjectSessions.md), [TestSetupGuard](TestSetupGuard.md), [TestingSteps](../../adapter/graph/TestingSteps.md) and 1 more.
