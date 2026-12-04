# AgentPacks

Package `com.davidparry.factory.adapter.pass`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/pass/AgentPacks.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/pass/AgentPacks.java).

## The type

Every agent pack on the classpath, each `agents/<pack>/agent.md` with a prompt template at `prompts/<id>.jinja`, and a system template at `prompts/<id>.system.jinja` when it has one. A pack without an `id` or a `model-role`, a pack whose template is missing, two packs with one id, and a classpath without any pack all fail startup.

Public surface:

- `static AgentPacks load(ResourceLoader resourceLoader)`: The packs `resourceLoader` finds on the classpath.
- `AgentPack pack(AgentId id)`: The pack of `id`.
- `List<AgentPack> all()`: Every pack, sorted by agent id.
- `HumanRulebook rulebook()`: The rules each pack sets for holding a run for a person.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. `AgentPacks.load` uses `ResourceLoader`.

## Training

1. What is `AgentPacks` responsible for?
2. Which methods does `AgentPacks` expose?
3. What does the test `aPackIsReadFromItsManifestAndItsPromptIsThere` cover?

### Answers

1. Every agent pack on the classpath, each `agents/<pack>/agent.md` with a prompt template at `prompts/<id>.jinja`, and a system template at `prompts/<id>.system.jinja` when it has one.
2. `load`, `pack`, `all`, `rulebook`.
3. `aPackIsReadFromItsManifestAndItsPromptIsThere` in [factory-core/src/test/java/com/davidparry/factory/adapter/pass/AgentPacksTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/pass/AgentPacksTest.java) is the first test of `AgentPacks`. It exercises the behavior named by that method: a pack is read from its manifest and its prompt is there. Other tests in that file: `aSystemTemplateBesideThePromptIsThePacksSystemPrompt`, `aClasspathWithoutPacksOrWithTwoOfOneIdFailsStartup`, `aPackNeedsAnIdARoleAndAPrompt`, `frontMatterNothingReadsOrOfTheWrongShapeIsRefusedByName`, `aPackOutsideAnAgentsFolderIsNamedByWhereItIs`, `aClasspathThatCannotBeReadFailsStartup`.
