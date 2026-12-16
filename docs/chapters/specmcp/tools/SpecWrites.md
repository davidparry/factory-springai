# SpecWrites

Package `com.davidparry.factory.specmcp.tools`. Source: [factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/tools/SpecWrites.java](../../../../factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/tools/SpecWrites.java).

## The type

The tools that change the catalog. Each reads the catalog fresh, refuses a write that would leave it structurally invalid, settles every ask the change touches, and writes back exactly the files that changed. Wording findings do not block a write; they are reported for a reword.

Package-private and protected members:

- `static SpecException unknownId(String id)`: The refusal every lookup by id shares.
- `Map<String, Object> create(Arguments arguments)`: An actionable requirement, an ask preserving a request, or a child of the `parent` ask.
- `Map<String, Object> reword(Arguments arguments)`: A new title, story or criteria for one requirement, keeping its id, status and files.
- `Map<String, Object> update(Arguments arguments)`: One requirement changed in place, its parent link included.
- `Map<String, Object> delete(Arguments arguments)`: Remove a requirement, an ask's children with it when `cascade` says so.
- `Map<String, Object> decide(Arguments arguments)`: Decisions recorded on an ask with no wizard: proposals accepted, rejected or excluded by number, questions answered, the decomposition marked complete, the user's confirmation recorded.
- `Map<String, Object> markImplemented(Arguments arguments)`: Mark a requirement implemented, which only a GREEN test run allows.
- `Map<String, Object> include(Arguments arguments)`: List a spec file under a catalog document's includes, writing it as an empty spec when it is new.
- `static String relativeTo(String dir, String target)`: `target`, relative to the root document's directory, written relative to `dir`.

## Training

1. What is `SpecWrites` responsible for?
2. Which package-private or protected methods does `SpecWrites` declare?
3. What does the test `anAskCanBeTitledAndToldInTheUsersOwnWords` cover?

### Answers

1. The tools that change the catalog.
2. `unknownId`, `create`, `reword`, `update`, `delete`, `decide`, `markImplemented`, `include`, `relativeTo`.
3. `anAskCanBeTitledAndToldInTheUsersOwnWords` in [factory-spec-mcp/src/test/java/com/davidparry/factory/specmcp/tools/SpecWritesTest.java](../../../../factory-spec-mcp/src/test/java/com/davidparry/factory/specmcp/tools/SpecWritesTest.java) is the first test of `SpecWrites`. It exercises the behavior named by that method: an ask can be titled and told in the users own words. Other tests in that file: `aTitleAlreadyInTheCatalogDrawsAWarning`, `anAsksRequestIsKeptUnlessNewWordsReplaceIt`, `anActionableRequirementTakesNewCriteria`, `unlinkingFromSomethingThatIsNotAnAskOrIsGoneTouchesNoAsk`, `aChildRewordedToTheSameWordsKeepsItsAcceptance`, `aChildRewordedSinceItWasAcceptedWaitsForANewDecision`, `aChildPlacedUnderItsBareTitleTakesThatProposalsRow`, `theUserMayAcceptAChildTheRulesBlockAndTheAutomaticKindMayNot`, `aChildRewordedUnderAnAskThatHasNoRowForItJoinsUnaccepted`, `anAskWithoutChildrenIsDeletedAndAChildsFeatureFileIsNamed`, `aChildWhoseAskIsGoneOrHoldsNoRowForItIsDeletedPlainly`, `anIncludeIsRefusedWhenItEscapesIsNotJsonOrComesFromOutsideTheCatalog`, `anIncludeIsWrittenRelativeToTheDocumentListingItAndAdoptsAFileAlreadyThere`.
