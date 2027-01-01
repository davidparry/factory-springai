# TechnicalDesign

Package `com.davidparry.factory.domain.design`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/design/TechnicalDesign.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/design/TechnicalDesign.java).

## The type

Structured output of the design-technical agent. It copies the application the survey found, names each change against a requirement id the component draft already cites, and leaves a choice open only when the tree does not settle it. It also carries the technical requirements the step writes into the checkout, each with a Given/When/Then test, and the design those requirements belong to. The step writes that design into `design/technical-design.md`.

Public surface:

- `TechnicalDesign(Application application, List<Change> changes, List<Decision> openDecisions, List<Requirement> requirements, String design)`
- `TechnicalDesign(List<Requirement> requirements, String design)`: A design that names technical requirements and a narrative, with no survey fields yet.
- `static String criterion(String given, String when, String then)`: Formats a criterion without repeating a clause's keyword when the draft supplied it.

Nested record `TechnicalDesign.Application`: The application the survey found: its name, language, build, and what is already there.

- `Application(String name, String language, String build, String present)`

Nested record `TechnicalDesign.Change`: One change the task plan calls for, citing a requirement id the draft already cites.

- `Change(String requirementId, String work)`

Nested record `TechnicalDesign.Decision`: A choice the tree leaves open, with the two options it does not decide between.

- `Decision(String question, String first, String second)`

Nested record `TechnicalDesign.Requirement`: One technical requirement: the story, and the given, when and then of its test.

- `Requirement(String title, String story, String given, String when, String then)`

## Training

1. What is `TechnicalDesign` responsible for?
2. Which methods does `TechnicalDesign` expose?
3. Which project types use `TechnicalDesign`?

### Answers

1. Structured output of the design-technical agent.
2. `criterion`.
3. [AgentConfig](../../config/AgentConfig.md), [CatalogSteps](../../adapter/graph/CatalogSteps.md), [DeliveryBrief](../delivery/DeliveryBrief.md), [FactoryRoute](../../adapter/graph/FactoryRoute.md), [ReviewBrief](../testing/ReviewBrief.md), [RunPass](../../adapter/graph/RunPass.md), [SessionRepositories](../readiness/SessionRepositories.md), [TechnicalDesignGuard](TechnicalDesignGuard.md) and 2 more.
