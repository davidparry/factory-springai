# HumanBlock

Package `com.davidparry.factory.adapter.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/agent/HumanBlock.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/agent/HumanBlock.java).

## The type

Reads `agent.md`'s `human` block: when the run stops for a person, the page they read, what they may decide, the answer form, and the inboxes the link goes to.

Package-private and protected members:

- `String REVIEW_PAGE`
- `String FAILURE_PAGE`
- `String CONFIRM_PAGE`
- `static HumanRules parse(AgentId id, Object raw)`: The rules `raw`, the `human` block of pack `id`, holds; none when it is absent.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Boot.** Starts the process, serves HTTP and the actuator endpoints, binds application.yml onto @ConfigurationProperties classes, and auto-configures beans under conditions, among them the factory's own @ConditionalOnBackend. The admin API's token filter is a servlet filter. HumanBlock uses `DurationStyle` in this file.
- **Jackson.** Jackson 3's JsonMapper reads and writes the factory's JSON: board payloads, intake messages, status notices and board events, the Redis store's documents, the JDBC store's proposition sources, and model replies. Its YAMLMapper writes and reads the properties at the top of each Obsidian note. Records bind through their canonical constructors; a body that is checked or edited in place, such as a reply against its schema or an Ollama request, is read as a tree. Its annotations, such as @JsonInclude on a status notice and @JsonIgnoreProperties on an intake event, keep the com.fasterxml.jackson.annotation package Jackson 3 shares with Jackson 2. HumanBlock uses `JsonNode` in this file.

## Training

1. What is `HumanBlock` responsible for?
2. Which package-private or protected methods does `HumanBlock` declare?
3. What does the test `aPackWithoutTheBlockNeverAsks` cover?

### Answers

1. Reads `agent.md`'s `human` block: when the run stops for a person, the page they read, what they may decide, the answer form, and the inboxes the link goes to.
2. `parse`.
3. `aPackWithoutTheBlockNeverAsks` in [factory-core/src/test/java/com/davidparry/factory/adapter/agent/HumanBlockTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/agent/HumanBlockTest.java) is the first test of `HumanBlock`. It exercises the behavior named by that method: a pack without the block never asks. Other tests in that file: `everyConditionIsReadInOrderWithItsDefaults`, `theDefaultPagesShowTheFactsAndTheDefaultFormAsksForANote`, `aConfirmRuleAsksBeforeDesignOnItsOwnPageAndNotAfterATry`, `anOutputRuleChecksTheOutputAgainstItsSchemaKeysAsWritten`, `aRuleCarriesItsOwnPageOutcomesFormAndInboxes`, `theLoaderReadsTheBlockAndAddsTheDecisionsSlice`, `aPackThatAlreadyReadsDecisionsKeepsItsOwnRead`, `theMemorySelectorAndImprovementAgentsCannotAsk`, `unknownKeysAreRefusedAtEveryLevel`, `aBlockNeedsRulesThatSayWhen`, `outcomesComeFromTheRulesSide`, `aBlankHintIsLeftOff`, `pagesAndFormsAreCheckedWhenThePackLoads`, `aRuleThatCanNeverAskIsRefused`, `expiryAndRerunsAreChecked`.
