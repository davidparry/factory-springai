# ComponentDraft

Package `com.davidparry.factory.domain.design`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/design/ComponentDraft.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/design/ComponentDraft.java).

## The type

Structured output of the design-components agent: each component names the requirement ids it covers. The draft's own components are its first option, `PRIMARY`; it may propose up to `ALTERNATIVES` others, from which code selects one.

Public surface:

- `ComponentDraft(List<Component> components, String rationale, List<Alternative> alternatives)`
- `String PRIMARY = "primary"`: The id of the option the draft's own components make.
- `int ALTERNATIVES = 2`: The most other options a draft proposes, three options in all.
- `ComponentDraft(List<Component> components, String rationale)`
- `List<Alternative> options()`: Every option, the draft's own first.
- `ComponentDraft chosen(String id)`: The draft of option `id` alone; this draft's own components when no alternative has that id.
- `String compared(String requirements)`: Every option as the reviewers that score them read it.
- `List<String> names()`: The component names, in draft order.
- `static ComponentDraft named(String rationale, String... names)`: A draft whose components are named and each cite `AC-1`.

Nested record `ComponentDraft.Alternative`: One other way to divide the work.

- `Alternative(String id, List<Component> components, String rationale)`
- `ComponentDraft draft()`

Nested record `ComponentDraft.Component`: One component: its id, name and responsibility, and the acceptance-criterion ids, such as `AC-1`, it exists to satisfy.

- `Component(String id, String name, String responsibility, List<String> requirementIds)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Jackson.** Jackson 3's JsonMapper reads and writes the factory's JSON: board payloads, intake messages, status notices and board events, the Redis store's documents, the JDBC store's proposition sources, and model replies. Its YAMLMapper writes and reads the properties at the top of each Obsidian note. Records bind through their canonical constructors; a body that is checked or edited in place, such as a reply against its schema or an Ollama request, is read as a tree. Its annotations, such as @JsonInclude on a status notice and @JsonIgnoreProperties on an intake event, keep the com.fasterxml.jackson.annotation package Jackson 3 shares with Jackson 2. ComponentDraft uses `JsonInclude` in this file.

## Training

1. What is `ComponentDraft` responsible for?
2. Which methods does `ComponentDraft` expose?
3. What does the test `aComponentNeedsAnIdAndAName` cover?

### Answers

1. Structured output of the design-components agent: each component names the requirement ids it covers.
2. `options`, `chosen`, `compared`, `names`, `named`.
3. `aComponentNeedsAnIdAndAName` in [factory-core/src/test/java/com/davidparry/factory/domain/design/ComponentDraftTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/design/ComponentDraftTest.java) is the first test of `ComponentDraft`. It exercises the behavior named by that method: a component needs an id and a name. Other tests in that file: `whatADraftLeavesOutIsEmpty`.
