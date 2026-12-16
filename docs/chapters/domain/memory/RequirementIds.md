# RequirementIds

Package `com.davidparry.factory.domain.memory`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/memory/RequirementIds.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/memory/RequirementIds.java).

## The type

The requirement ids a requirements text defines: each id that opens a line, after any list marker, and is followed by a colon, a full stop or a bracket, such as `AC-1` in `AC-1: Refunds are audited.` or `REQ-10` in `- REQ-10) Store a card`. An id mentioned inside a sentence is not defined there.

Public surface:

- `static Set<String> defined(String text)`: Every id `text` defines, in the order each is first defined; empty for no text.
- `static Set<String> covered(String text)`: The ids a design has to cover: the acceptance criteria `text` defines, each an `AC-` id, since a requirement is covered through its criteria.

## Training

1. What is `RequirementIds` responsible for?
2. Which methods does `RequirementIds` expose?
3. What does the test `anIdThatOpensALineIsDefinedInTheOrderItFirstAppears` cover?

### Answers

1. The requirement ids a requirements text defines: each id that opens a line, after any list marker, and is followed by a colon, a full stop or a bracket, such as `AC-1` in `AC-1: Refunds are audited.` or `REQ-10` in `- REQ-10) Store a card`.
2. `defined`, `covered`.
3. `anIdThatOpensALineIsDefinedInTheOrderItFirstAppears` in [factory-core/src/test/java/com/davidparry/factory/domain/memory/RequirementIdsTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/memory/RequirementIdsTest.java) is the first test of `RequirementIds`. It exercises the behavior named by that method: an id that opens a line is defined in the order it first appears. Other tests in that file: `noTextDefinesNothing`, `aRequirementIsCoveredThroughItsCriteria`, `aTextWithNoCriterionHasEveryIdItDefinesCovered`.
