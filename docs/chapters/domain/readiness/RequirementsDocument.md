# RequirementsDocument

Package `com.davidparry.factory.domain.readiness`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/readiness/RequirementsDocument.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/readiness/RequirementsDocument.java).

## The type

The requirements text every step of a run works from: the run policy wraps the newest requirements on the board in one for the readiness and risks agents, gives the same text to the components agent in a `ComponentBrief`, and to the task plan, traceability and the design review beside the component draft. Blank text is refused.

Public surface:

- `RequirementsDocument(String text)`

## Training

1. What is `RequirementsDocument` responsible for?
2. How is a `RequirementsDocument` constructed?
3. What does the test `refusesBlankText` cover?

### Answers

1. The requirements text every step of a run works from: the run policy wraps the newest requirements on the board in one for the readiness and risks agents, gives the same text to the components agent in a `ComponentBrief`, and to the task plan, traceability and the design review beside the component draft.
2. `RequirementsDocument(String text)`
3. `refusesBlankText` in [factory-core/src/test/java/com/davidparry/factory/domain/readiness/RequirementsDocumentTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/readiness/RequirementsDocumentTest.java) is the first test of `RequirementsDocument`. It exercises the behavior named by that method: refuses blank text.
