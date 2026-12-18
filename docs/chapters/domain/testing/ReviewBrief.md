# ReviewBrief

Package `com.davidparry.factory.domain.testing`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/testing/ReviewBrief.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/testing/ReviewBrief.java).

## The type

What the architecture review is shown: the requirements, after the survey's picture of the repository, the requirements this run wrote with their acceptance criteria, the technical design, the newest project facts, the scenarios, the unit step's tests, stubs and methods, the conventions and the outline of the code they touch as the spec server read it, and the factory's notes.

Public surface:

- `ReviewBrief(String requirements, List<SpecRequirement> written, TechnicalDesign design, ProjectFacts facts, ScenarioDraft scenarios, RedTests tests, String outline, List<String> notes)`
- `ReviewBrief with(List<SpecRequirement> found, ProjectFacts newest, String read, List<String> added)`: The same brief, with the requirements this run wrote, the newest facts, the outline the factory read and its notes.
- `String render()`: The agent's user message, leaving out each part the brief does not hold.

## Training

1. What is `ReviewBrief` responsible for?
2. Which methods does `ReviewBrief` expose?
3. Which project types use `ReviewBrief`?

### Answers

1. What the architecture review is shown: the requirements, after the survey's picture of the repository, the requirements this run wrote with their acceptance criteria, the technical design, the newest project facts, the scenarios, the unit step's tests, stubs and methods, the conventions and the outline of the code they touch as the spec server read it, and the factory's notes.
2. `with`, `render`.
3. [AgentConfig](../../config/AgentConfig.md), [FactoryRoute](../../adapter/graph/FactoryRoute.md) and [TestingSteps](../../adapter/graph/TestingSteps.md).
