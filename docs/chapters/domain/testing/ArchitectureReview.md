# ArchitectureReview

Package `com.davidparry.factory.domain.testing`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/testing/ArchitectureReview.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/testing/ArchitectureReview.java).

## The type

Structured output of the `architecture.review` agent: whether the scenarios, the unit tests, the stubs and the methods the testing steps wrote carry the requirements and the design into the code as it is laid out, and for a verdict of `revise` the findings that say what is wrong and the change that fixes it. A scenario finding sends the run back to the scenarios, and the unit tests after them; findings about the code alone send it back to the unit tests. The factory marks the review that still asks for changes on the last round `final`, which a person decides instead, so `final` is optional in the agent's schema, absent reads as not final, and whatever the agent put there is replaced.

Public surface:

- `ArchitectureReview(String verdict, List<Finding> findings, Boolean last, String redFingerprint, Assessment assessment)`
- `ArchitectureReview(String verdict, List<Finding> findings, Boolean last, String redFingerprint)`
- `ArchitectureReview(String verdict, List<Finding> findings, Boolean last)`
- `String APPROVED = "approved"`: The tests stand as they are.
- `String REVISE = "revise"`: The findings say what to change.
- `String SCENARIO = "scenario"`: A finding about a scenario of the draft.
- `List<String> TARGETS = List.of(SCENARIO, "stub", "member", "test")`: What a finding is about: a scenario, a stub, a method added to a type that exists, or a test file.
- `List<String> SCENARIO_KINDS = List.of("misstated-rule", "missing-rule", "extra-behavior")`: What a scenario finding says: it states a rule otherwise, leaves one out, or adds behavior none asked for.
- `List<String> CODE_KINDS`: What a finding about a stub, a method or a test says.
- `List<String> HOMED = List.of("belongs-on-existing-type", "duplicates-existing")`: The kinds whose finding names, as its home, the existing type the code belongs on.
- `boolean approved()`: Whether the review lets the tests stand.
- `boolean scenarios()`: Whether a finding is about a scenario, so the scenarios are written again before the unit tests.
- `ArchitectureReview marked(boolean closing)`: The same verdict and findings, marked final, or not, by the factory.
- `ArchitectureReview reviewed(boolean closing, String fingerprint)`: Pins the accepted RED checkout, independently of any fingerprint in the model's output.
- `ArchitectureReview heldTo(int threshold)`

Nested record `ArchitectureReview.Finding`: One thing to change.

- `Finding(String target, String ref, String requirementId, String kind, String problem, String change, String home)`
- `String note()`: The finding as the note the step that writes its target again is given.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Jackson.** Jackson 3's JsonMapper reads and writes the factory's JSON: board payloads, intake messages, status notices and board events, the Redis store's documents, the JDBC store's proposition sources, and model replies. Its YAMLMapper writes and reads the properties at the top of each Obsidian note. Records bind through their canonical constructors; a body that is checked or edited in place, such as a reply against its schema or an Ollama request, is read as a tree. Its annotations, such as @JsonInclude on a status notice and @JsonIgnoreProperties on an intake event, keep the com.fasterxml.jackson.annotation package Jackson 3 shares with Jackson 2. ArchitectureReview uses `JsonInclude` in this file.

## Training

1. What is `ArchitectureReview` responsible for?
2. Which methods does `ArchitectureReview` expose?
3. Which project types use `ArchitectureReview`?

### Answers

1. Structured output of the `architecture.review` agent: whether the scenarios, the unit tests, the stubs and the methods the testing steps wrote carry the requirements and the design into the code as it is laid out, and for a verdict of `revise` the findings that say what is wrong and the change that fixes it.
2. `approved`, `scenarios`, `marked`, `reviewed`, `heldTo`.
3. [AgentConfig](../../config/AgentConfig.md), [ArchitectureReviewGuard](ArchitectureReviewGuard.md), [FactoryRoute](../../adapter/graph/FactoryRoute.md), [RouteRules](../route/RouteRules.md), [TestingSteps](../../adapter/graph/TestingSteps.md), [WorkAgent](../../a2a/WorkAgent.md) and [WorkflowView](../../adapter/graph/WorkflowView.md).
