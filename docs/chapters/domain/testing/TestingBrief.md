# TestingBrief

Package `com.davidparry.factory.domain.testing`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/testing/TestingBrief.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/testing/TestingBrief.java).

## The type

What the testing agents are shown: the requirements, the requirements this run wrote with their acceptance criteria, the technical design, the newest project facts, for the unit step the scenarios already written, and the factory's notes, such as the steps that still lack a definition or why the last attempt was not RED. The setup step's brief holds only the requirements, the facts and the notes, since it chooses recipes from the facts and runs on the judge's small window.

Public surface:

- `TestingBrief(String requirements, List<SpecRequirement> written, TechnicalDesign design, ProjectFacts facts, ScenarioDraft scenarios, List<String> notes)`
- `TestingBrief with(List<SpecRequirement> found, ProjectFacts newest, List<String> added)`: The same brief, with the requirements this run wrote, the newest facts and the factory's notes.
- `String render()`: The agent's user message, leaving out each part the brief does not hold.

## Training

1. What is `TestingBrief` responsible for?
2. Which methods does `TestingBrief` expose?
3. Which project types use `TestingBrief`?

### Answers

1. What the testing agents are shown: the requirements, the requirements this run wrote with their acceptance criteria, the technical design, the newest project facts, for the unit step the scenarios already written, and the factory's notes, such as the steps that still lack a definition or why the last attempt was not RED.
2. `with`, `render`.
3. [AgentConfig](../../config/AgentConfig.md), [FactoryRoute](../../adapter/graph/FactoryRoute.md), [ReviewBrief](ReviewBrief.md) and [TestingSteps](../../adapter/graph/TestingSteps.md).
