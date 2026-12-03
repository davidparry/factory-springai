# HumanBlock

Package `com.davidparry.factory.adapter.pass`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/pass/HumanBlock.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/pass/HumanBlock.java).

## The type

Reads `agent.md`'s `human` block: when the run stops for a person, the page they read, what they may decide, the answer form, and the inboxes the link goes to.

Package-private and protected members:

- `String REVIEW_PAGE`
- `String FAILURE_PAGE`
- `static HumanRules parse(AgentId id, Object raw)`: The rules `raw`, the `human` block of pack `id`, holds; none when it is absent.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Boot.** Starts the process, serves HTTP and the actuator endpoints, binds application.yml onto @ConfigurationProperties classes, and auto-configures beans under conditions, among them the factory's own @ConditionalOnBackend. The admin API's token filter is a servlet filter. HumanBlock uses `DurationStyle` in this file.
- **Jackson.** Jackson 3's JsonMapper reads and writes the factory's JSON: the objects a context holds, intake messages, status notices and board events, DICE propositions in every store, a person's answers, and the summary a finished run is archived as. Its YAMLMapper writes and reads the properties at the top of each Obsidian note. Records bind through their canonical constructors; a stored context is read as a tree first, so each object's type name is checked before it is bound. HumanBlock uses `JsonNode` in this file.

## Training

1. What is `HumanBlock` responsible for?
2. Which package-private or protected methods does `HumanBlock` declare?
3. What does the test `aPackWithoutTheBlockNeverAsks` cover?

### Answers

1. Reads `agent.md`'s `human` block: when the run stops for a person, the page they read, what they may decide, the answer form, and the inboxes the link goes to.
2. `parse`.
3. `aPackWithoutTheBlockNeverAsks` in [factory-core/src/test/java/com/davidparry/factory/adapter/pass/HumanBlockTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/pass/HumanBlockTest.java) is the first test of `HumanBlock`. It exercises the behavior named by that method: a pack without the block never asks. Other tests in that file: `everyConditionIsReadInOrderWithItsDefaults`, `theDefaultPagesShowTheFactsAndTheDefaultFormAsksForANote`, `anOutputRuleChecksTheOutputAgainstItsSchemaKeysAsWritten`, `aRuleCarriesItsOwnPageOutcomesFormAndInboxes`, `theImprovementAgentsCannotAsk`, `unknownKeysAreRefusedAtEveryLevel`, `aBlockNeedsRulesThatSayWhen`, `outcomesComeFromTheRulesSide`, `pagesAndFormsAreCheckedWhenThePackLoads`, `aRuleThatCanNeverAskIsRefused`, `expiryAndRerunsAreChecked`.
