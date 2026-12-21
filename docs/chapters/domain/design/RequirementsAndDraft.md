# RequirementsAndDraft

Package `com.davidparry.factory.domain.design`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/design/RequirementsAndDraft.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/design/RequirementsAndDraft.java).

## The type

What the traceability and technical agents are shown: the requirements, and the component draft whose requirement ids their answer must cite, as `TraceabilityGuard` and `TechnicalDesignGuard` check it against the board, and for the technical design the notes that say what the design review found.

Public surface:

- `RequirementsAndDraft(String requirements, ComponentDraft draft, List<String> notes)`
- `RequirementsAndDraft(String requirements, ComponentDraft draft)`: The requirements and the draft, with no notes.
- `String render()`: The agent's user message: the requirements, then one line per component with the ids it cites, then the notes.

## Training

1. What is `RequirementsAndDraft` responsible for?
2. Which methods does `RequirementsAndDraft` expose?
3. What does the test `theMessageShowsTheRequirementsThenEachComponentWithTheIdsItCites` cover?

### Answers

1. What the traceability and technical agents are shown: the requirements, and the component draft whose requirement ids their answer must cite, as `TraceabilityGuard` and `TechnicalDesignGuard` check it against the board, and for the technical design the notes that say what the design review found.
2. `render`.
3. `theMessageShowsTheRequirementsThenEachComponentWithTheIdsItCites` in [factory-core/src/test/java/com/davidparry/factory/domain/design/RequirementsAndDraftTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/design/RequirementsAndDraftTest.java) is the first test of `RequirementsAndDraft`. It exercises the behavior named by that method: the message shows the requirements then each component with the ids it cites. Other tests in that file: `notesFollowTheDraftAndNoNotesLeaveTheMessageAsItWas`, `theRequirementsAndTheDraftAreRequired`.
