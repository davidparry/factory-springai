# TechnicalDesignDocument

Package `com.davidparry.factory.domain.design`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/design/TechnicalDesignDocument.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/design/TechnicalDesignDocument.java).

## The type

The technical design written down so it can be read beside the requirements. It is produced only when a change adds behavior the survey does not already contain, and every section is headed by the requirement id that change cites, followed by the Given/When/Then scenario for that id.

Public surface:

- `TechnicalDesignDocument(String text, List<String> requirementIds)`
- `String FILE = "design/technical-design.md"`: The file name, under the application's `design` directory.
- `static Optional<TechnicalDesignDocument> of(TechnicalDesign design)`: The document for `design`, or empty when every change updates behavior the survey already contains.

## Training

1. What is `TechnicalDesignDocument` responsible for?
2. Which methods does `TechnicalDesignDocument` expose?
3. What does the test `anUpdateOfBehaviorTheSurveyContainsHasNoDocument` cover?

### Answers

1. The technical design written down so it can be read beside the requirements.
2. `of`.
3. `anUpdateOfBehaviorTheSurveyContainsHasNoDocument` in [factory-core/src/test/java/com/davidparry/factory/domain/design/TechnicalDesignDocumentTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/design/TechnicalDesignDocumentTest.java) is the first test of `TechnicalDesignDocument`. It exercises the behavior named by that method: an update of behavior the survey contains has no document. Other tests in that file: `anAdditionIsADocumentHeadedByTheRequirementAndItsScenario`.
