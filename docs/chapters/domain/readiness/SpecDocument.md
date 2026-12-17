# SpecDocument

Package `com.davidparry.factory.domain.readiness`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/readiness/SpecDocument.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/readiness/SpecDocument.java).

## The type

The requirements catalog a checkout holds under `requirements/`, as it reads. The root is `requirements/requirements.json`. It may list child files in `includes`, each path relative to the file that declares it and kept inside `requirements/`. The tree reads depth-first as one backlog, and an id is unique across every file. The shape is the spec tool's: a project, a description, and requirements that are either an ask (the person's request, kept verbatim) or a requirement derived from it. Nothing here writes the catalog. The spec server is its only writer, and the factory calls it with what these methods work out: from the catalog as it stands, which file a new ask goes in, what an attempt wrote, and what a person reads before confirming an ask; from a step's reply, each requirement's title, story and criteria, a scenario written over several lines kept as one criterion, and criteria that tell one story kept as one requirement.

Public surface:

- `int MAX_PER_FILE = 20`: How many requirements a catalog file holds before a new ask goes in a file of its own.
- `String TECHNICAL = "technical.json"`: The file, beside the root, the technical design's requirements go in.
- `static SpecDocument load(Path catalog)`: The catalog at `catalog`, twenty requirements a file, or an empty one when the file is not there yet.
- `static SpecDocument load(Path catalog, int maxPerFile)`: The catalog at `catalog` and every file it includes, or an empty one when the root is not there yet.
- `List<Entry> entries()`: Every requirement in catalog order, with the file it is in and a fingerprint of its wording.
- `List<String> files()`: Every file the catalog names, relative to the folder, in catalog order, the root first.
- `Optional<String> emptyAsk(String request)`: An ask that holds exactly `request`, stripped, with nothing derived from it and no confirmation: one recorded for these words that no requirement was written under.
- `Map<String, List<Integer>> pending()`: The numbers of each ask's proposals still pending, by ask; an ask with none is left out.
- `Optional<String> latestAsk()`: The ask with the highest number, which in a split catalog is not always the last one read.
- `List<String> derived(String ask)`: The requirements `ask` lists as derived from it; empty for an id that is not an ask.
- `boolean confirmed(String ask)`: Whether `ask` records its decomposition confirmed, which the spec server lets only `by: user` set.
- `boolean ready(String ask)`: Whether `ask` records its decomposition ready, as the spec server judged it when it last decided on it.
- `List<Integer> approvable(String ask)`: The numbers of `ask`'s proposals a person's approval accepts: each one the server's review accepted, and each one still pending.
- `Placement place(String request)`: The file, relative to the folder, a new ask for `request` goes in: the root while it holds fewer requirements than a file may, otherwise a file not yet in the catalog, named for the request's business area.
- `boolean includes(String file)`: Whether the catalog names `file`, a path relative to the folder.
- `String outline(String ask)`: What a person reads to confirm `ask`: its request and file, then each requirement derived from it with its file, who accepted its words, its story and its criteria, then each proposal still pending, which approving accepts as well, and each one the server rejected, which holds the ask back.
- `static String request(String requirements)`: The person's request in `requirements`, the text the board holds: when it opens with the architecture overview, only its last paragraph, the request, and nothing when that is all it holds.
- `static String request(BoardView board)`: The person's request on `board`: the newest requirements text the catalog step did not write, as `request(String)` reads it.
- `static List<Drafted> drafted(List<CatalogDraft.Criterion> criteria)`: Each criterion of a catalog reply as the requirement it becomes.
- `static boolean phrased(String criterion)`: Whether `criterion` names a given, a when and a then, as the spec server requires of each.

Nested record `SpecDocument.Entry`: One requirement as the catalog holds it: its id and title, the file it is in, whether it is an ask, a fingerprint of its title, story, and criteria, and its criteria.

- `Entry(String id, String title, String file, boolean ask, String wording, List<String> criteria)`

Nested record `SpecDocument.Placement`: Where a new ask goes: a file relative to the folder, and whether the catalog already includes it.

- `Placement(String file, boolean included)`

Nested record `SpecDocument.Drafted`: One requirement of a catalog reply, as the spec server is asked to write it.

- `Drafted(String title, String story, List<String> criteria)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Jackson.** Jackson 3's JsonMapper reads and writes the factory's JSON: board payloads, intake messages, status notices and board events, the Redis store's documents, the JDBC store's proposition sources, and model replies. Its YAMLMapper writes and reads the properties at the top of each Obsidian note. Records bind through their canonical constructors; a body that is checked or edited in place, such as a reply against its schema or an Ollama request, is read as a tree. Its annotations, such as @JsonInclude on a status notice and @JsonIgnoreProperties on an intake event, keep the com.fasterxml.jackson.annotation package Jackson 3 shares with Jackson 2. SpecDocument uses `JacksonException` in this file.

## Training

1. What is `SpecDocument` responsible for?
2. Which methods does `SpecDocument` expose?
3. What does the test `aMissingRootIsAnEmptyCatalogAndARootThatIsNotADocumentIsRefused` cover?

### Answers

1. The requirements catalog a checkout holds under `requirements/`, as it reads.
2. `load`, `entries`, `files`, `emptyAsk`, `pending`, `latestAsk`, `derived`, `confirmed`, `ready`, `approvable`, `place`, `includes`, `outline`, `request`, `drafted`, `phrased`.
3. `aMissingRootIsAnEmptyCatalogAndARootThatIsNotADocumentIsRefused` in [factory-core/src/test/java/com/davidparry/factory/domain/readiness/SpecDocumentTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/readiness/SpecDocumentTest.java) is the first test of `SpecDocument`. It exercises the behavior named by that method: a missing root is an empty catalog and a root that is not a document is refused. Other tests in that file: `everyRequirementIsReadWithItsFileAcrossTheIncludes`, `anIncludeThatCannotBeReadIsPassedOverAndTheRestStillReads`, `anAskIsFoundByItsRequestOnlyWhileNothingIsWrittenUnderItOrConfirmed`, `anAsksDerivedRequirementsConfirmationAndReadinessAreRead`, `theLatestAskIsTheHighestNumberWhereverItIsRead`, `aPersonsApprovalAcceptsThePendingAndTheAcceptedProposals`, `aNewAskGoesInTheRootUntilItIsFullThenInAFileOfItsOwn`, `theOutlineShowsTheRequestEachRequirementAndWhatHoldsTheAskBack`, `theRequestIsWhatFollowsAnArchitecturePicture`, `thePersonsRequestOnABoardIsTheNewestTextTheCatalogStepDidNotWrite`, `eachCriterionOfAReplyBecomesARequirementWithItsScenariosKeptTogether`, `criteriaThatTellTheSameStoryAreOneRequirementWithTheScenariosOfEach`, `aStepWithNothingOpenOpensAScenarioAndPunctuationAloneIsDropped`, `aCriterionWithoutAStoryIsGivenOneAndATitleFromIt`, `aTitleIsCutAtAWordAndNumberingInFrontIsDropped`, `aCriterionIsPhrasedWhenItNamesAGivenAWhenAndAThen`.
