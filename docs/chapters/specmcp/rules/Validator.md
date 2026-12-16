# Validator

Package `com.davidparry.factory.specmcp.rules`. Source: [factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/rules/Validator.java](../../../../factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/rules/Validator.java).

## The type

Structural validation of a spec: whether it is usable at all, as opposed to how well it is worded. Every issue starts with the id it is about, or `spec:` for the document. Questions about feature files go through `FeatureFiles`, so the rules read no files themselves.

Public surface:

- `Validator(FeatureFiles featureFiles)`
- `static boolean isStructuralIssue(String issue)`: Whether an issue is about the shape of the catalog rather than the words in it.
- `static Optional<String> structuralRepair(List<String> issues)`: What to do about the catalog-structure issues among `issues`, or empty when they are all about wording.
- `List<String> validate(Spec spec)`: Every issue in one document, empty when it is valid.
- `List<String> validateCatalog(SpecCatalog catalog)`: Every issue in the whole tree.

Nested interface `Validator.FeatureFiles`: What validation needs to know about the project's feature files.

- `boolean exists(String path)`: Whether `path`, relative to the project root, is a file.
- `boolean hasTag(String path, String tag)`: Whether the feature file at `path` carries `tag`, `@` included.

## Training

1. What is `Validator` responsible for?
2. Which methods does `Validator` expose?
3. What does the test `aDocumentNeedsAProjectAndRequirements` cover?

### Answers

1. Structural validation of a spec: whether it is usable at all, as opposed to how well it is worded.
2. `isStructuralIssue`, `structuralRepair`, `validate`, `validateCatalog`.
3. `aDocumentNeedsAProjectAndRequirements` in [factory-spec-mcp/src/test/java/com/davidparry/factory/specmcp/rules/ValidatorTest.java](../../../../factory-spec-mcp/src/test/java/com/davidparry/factory/specmcp/rules/ValidatorTest.java) is the first test of `Validator`. It exercises the behavior named by that method: a document needs a project and requirements. Other tests in that file: `everyRequirementIsCheckedForTheFieldsItNeeds`, `anAskKeepsItsRequestAndItsDecomposition`, `parentsAndDerivedRequirementsNameEachOther`, `aCatalogIsCheckedAcrossItsFiles`, `duplicatesAndRepeatedIncludesAreRepairedInTheFileNotByRewording`.
