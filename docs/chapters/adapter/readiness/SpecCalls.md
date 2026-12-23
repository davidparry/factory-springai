# SpecCalls

Package `com.davidparry.factory.adapter.readiness`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/readiness/SpecCalls.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/readiness/SpecCalls.java).

## The type

The calls the factory makes on a checkout's spec server itself, through `McpCalls`: it records the person's request as an ask, puts a new file in the catalog, writes each requirement of a step's reply under the ask, takes an attempt's writes back and sets aside the proposals they leave pending, validates the catalog, and records a person's confirmation. Only `confirm` sends `by: user`, and the caller makes it only for a person's recorded approval. Every other write leaves `by` to the server's default, `automatic`, so its deterministic review decides what it accepts. A reply the server marks as an error, or one that is not the JSON the server answers with, is `Refused`, in the server's own words.

Public surface:

- `static String ask(McpSyncClient client, String request, String file, AgentId step, AgentObserver observer)`: Records `request` as an ask in `file`, relative to the checkout, or in the root when it is blank.
- `static String create(McpSyncClient client, String parent, String title, String story, List<String> criteria, String file, AgentId step, AgentObserver observer)`: Writes one requirement derived from `parent`, or standing alone when it is blank, in `file`, or the root when that is blank; its id.
- `static void reword(McpSyncClient client, String id, List<String> criteria, AgentId step, AgentObserver observer)`: Changes a requirement's criteria without claiming that the new wording has been confirmed.
- `static void delete(McpSyncClient client, String id, boolean ask, AgentId step, AgentObserver observer)`: Removes `id`.
- `static void exclude(McpSyncClient client, String ask, List<Integer> numbers, String reason, AgentId step, AgentObserver observer)`: Sets `ask`'s proposals in `numbers` aside for `reason`, so they no longer hold it back.
- `static void include(McpSyncClient client, String file, AgentId step, AgentObserver observer)`: Puts `file`, relative to the checkout, in its catalog: the server writes it as an empty spec when it is not there and lists it in the root's includes.
- `static List<String> validate(McpSyncClient client, AgentId step, AgentObserver observer)`: The issues `validate_spec` finds in the catalog and every file it includes; empty when it is valid.
- `static Standing confirm(McpSyncClient client, String ask, List<Integer> accept, AgentId step, AgentObserver observer)`: Records a person's approval of `ask` as it stands: each proposal in `accept` is accepted, so the requirement it became is marked accepted by `user`, and the decomposition is marked complete and confirmed.

Nested record `SpecCalls.Standing`: An ask as the spec server judges it: whether it is ready, the proposals still pending, its open questions, why it is not ready, and the server's next step.

- `Standing(boolean ready, List<Integer> pending, List<String> questions, List<String> reasons, String nextStep)`

Nested class `SpecCalls.Refused`: The spec server refused a call, or answered it with something that is not its JSON reply.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **MCP Java SDK.** The Model Context Protocol, client and server. The factory calls clone_repository on the local git server for the checkout the catalog tools then write, and factory-spec-mcp serves each checkout's catalog tools on the SDK's own stdio server, without Spring. `SpecCalls.ask` uses `McpSyncClient`.
- **Jackson.** Jackson 3's JsonMapper reads and writes the factory's JSON: board payloads, intake messages, status notices and board events, the Redis store's documents, the JDBC store's proposition sources, and model replies. Its YAMLMapper writes and reads the properties at the top of each Obsidian note. Records bind through their canonical constructors; a body that is checked or edited in place, such as a reply against its schema or an Ollama request, is read as a tree. Its annotations, such as @JsonInclude on a status notice and @JsonIgnoreProperties on an intake event, keep the com.fasterxml.jackson.annotation package Jackson 3 shares with Jackson 2. SpecCalls uses `JacksonException` in this file.

## Training

1. What is `SpecCalls` responsible for?
2. Which methods does `SpecCalls` expose?
3. What does the test `anAskAndARequirementNameAFileAndAParentOnlyWhenTheyAreGiven` cover?

### Answers

1. The calls the factory makes on a checkout's spec server itself, through `McpCalls`: it records the person's request as an ask, puts a new file in the catalog, writes each requirement of a step's reply under the ask, takes an attempt's writes back and sets aside the proposals they leave pending, validates the catalog, and records a person's confirmation.
2. `ask`, `create`, `reword`, `delete`, `exclude`, `include`, `validate`, `confirm`.
3. `anAskAndARequirementNameAFileAndAParentOnlyWhenTheyAreGiven` in [factory-core/src/test/java/com/davidparry/factory/adapter/readiness/SpecCallsTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/readiness/SpecCallsTest.java) is the first test of `SpecCalls`. It exercises the behavior named by that method: an ask and a requirement name a file and a parent only when they are given. Other tests in that file: `aFileIsPutInTheCatalogByItsPathInTheCheckout`, `anAskGoesWithEverythingUnderItAndProposalsAreSetAsideByNumber`, `aValidCatalogHasNoIssueAndAnInvalidOneAlwaysNamesOne`, `aPersonsConfirmationIsSentByUserAndTheServersJudgementOfTheAskComesBack`, `aRefusalOrAReplyThatIsNotTheServersJsonIsRefusedInItsOwnWords`. Tests in [factory-app/src/integration/java/com/davidparry/factory/adapter/readiness/SpecCallsIT.java](../../../../factory-app/src/integration/java/com/davidparry/factory/adapter/readiness/SpecCallsIT.java): `theCatalogStepsCallsAreAnsweredByTheServerTheFactoryCarries`.
