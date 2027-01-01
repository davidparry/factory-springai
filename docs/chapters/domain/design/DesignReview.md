# DesignReview

Package `com.davidparry.factory.domain.design`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/design/DesignReview.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/design/DesignReview.java).

## The type

Structured output of the `architecture.design-review` agent: whether the component draft and the task plan carry the requirements into the product as it is laid out, and for a verdict of `revise` the findings that say what is wrong and the change that fixes it. A component finding sends the run back to the components, and the task plan after them; task findings alone send it back to the task plan. The factory marks the review that still asks for changes on the last round `final`, which a person decides instead, so `final` is optional in the agent's schema, absent reads as not final, and whatever the agent put there is replaced.

Public surface:

- `DesignReview(String verdict, List<Finding> findings, Boolean last, Assessment assessment)`
- `DesignReview(String verdict, List<Finding> findings, Boolean last)`
- `String APPROVED = "approved"`: The design stands as it is.
- `String REVISE = "revise"`: The findings say what to change.
- `String COMPONENT = "component"`: A finding about a component of the draft.
- `String TASK = "task"`: A finding about a task of the plan.
- `List<String> TARGETS = List.of(COMPONENT, TASK)`: What a finding is about: a component or a task.
- `List<String> COMPONENT_KINDS`: What a component finding says: the component is not needed, one is missing, it holds more than one responsibility, it duplicates what the product has, or its boundary is in the wrong place.
- `String MISSING_TASK = "missing-task"`: A task finding whose criterion has no task, so it points at the component that cites the criterion.
- `List<String> TASK_KINDS = List.of(MISSING_TASK, "extra-task", "not-tied", "wrong-place")`: What a task finding says: a criterion has no task, a task is not needed, a task is not tied to the criterion it cites, or it is on the wrong component.
- `boolean approved()`: Whether the review lets the design stand.
- `boolean components()`: Whether a finding is about a component, so the components are drafted again before the task plan.
- `DesignReview marked(boolean closing)`: The same verdict and findings, marked final, or not, by the factory.
- `DesignReview heldTo(int threshold)`: An approval whose scores fall short is refused, since a review that asks for changes has to point at what to change.

Nested record `DesignReview.Finding`: One thing to change.

- `Finding(String target, String ref, String requirementId, String kind, String problem, String change)`
- `String note()`: The finding as the note the step that writes its target again is given.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Jackson.** Jackson 3's JsonMapper reads and writes the factory's JSON: board payloads, intake messages, status notices and board events, the Redis store's documents, the JDBC store's proposition sources, and model replies. Its YAMLMapper writes and reads the properties at the top of each Obsidian note. Records bind through their canonical constructors; a body that is checked or edited in place, such as a reply against its schema or an Ollama request, is read as a tree. Its annotations, such as @JsonInclude on a status notice and @JsonIgnoreProperties on an intake event, keep the com.fasterxml.jackson.annotation package Jackson 3 shares with Jackson 2. DesignReview uses `JsonInclude` in this file.

## Training

1. What is `DesignReview` responsible for?
2. Which methods does `DesignReview` expose?
3. What does the test `aReviewTrimsWhatItSaysAndTellsWhetherItSendsTheComponentsBack` cover?

### Answers

1. Structured output of the `architecture.design-review` agent: whether the component draft and the task plan carry the requirements into the product as it is laid out, and for a verdict of `revise` the findings that say what is wrong and the change that fixes it.
2. `approved`, `components`, `marked`, `heldTo`.
3. `aReviewTrimsWhatItSaysAndTellsWhetherItSendsTheComponentsBack` in [factory-core/src/test/java/com/davidparry/factory/domain/design/DesignReviewTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/design/DesignReviewTest.java) is the first test of `DesignReview`. It exercises the behavior named by that method: a review trims what it says and tells whether it sends the components back. Other tests in that file: `aFindingIsTheNoteTheStepThatWritesItsTargetAgainIsGiven`, `finalIsTheFactorysMarkAndReadsAsNotFinalWhenTheAgentLeavesItOut`, `theKindsFitTheirTargets`.
