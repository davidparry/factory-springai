# RequirementsDocument

Package `com.davidparry.factory.domain.readiness`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/readiness/RequirementsDocument.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/readiness/RequirementsDocument.java).

## The type

The requirements text a run works from: `EmbabelRuns` binds it to the run's process as the run starts, and the screen, readiness and design steps read it from the blackboard. Blank text is refused.

Public surface:

- `RequirementsDocument(String text)`

## Training

1. What is `RequirementsDocument` responsible for?
2. How is a `RequirementsDocument` constructed?
3. What does the test `refusesBlankText` cover?

### Answers

1. The requirements text a run works from: `EmbabelRuns` binds it to the run's process as the run starts, and the screen, readiness and design steps read it from the blackboard.
2. `RequirementsDocument(String text)`
3. `refusesBlankText` in [factory-core/src/test/java/com/davidparry/factory/domain/readiness/RequirementsDocumentTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/readiness/RequirementsDocumentTest.java) is the first test of `RequirementsDocument`. It exercises the behavior named by that method: refuses blank text.
