# Selection

Package `com.davidparry.factory.domain.assurance`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/assurance/Selection.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/assurance/Selection.java).

## The type

The alternative code chose. An alternative with a critical security finding, or one either reviewer left unscored, is dropped; the highest sum of the two scores wins, and a tie keeps the earlier one.

Public surface:

- `Selection(String chosen, List<Ranked> ranked, boolean confirm)`
- `static Selection of(List<String> options, OptionScores architecture, SecurityReview security, boolean confirm)`
- `boolean none()`

Nested record `Selection.Ranked`:

- `Ranked(String option, int architecture, int security, boolean eligible)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Jackson.** Jackson 3's JsonMapper reads and writes the factory's JSON: board payloads, intake messages, status notices and board events, the Redis store's documents, the JDBC store's proposition sources, and model replies. Its YAMLMapper writes and reads the properties at the top of each Obsidian note. Records bind through their canonical constructors; a body that is checked or edited in place, such as a reply against its schema or an Ollama request, is read as a tree. Its annotations, such as @JsonInclude on a status notice and @JsonIgnoreProperties on an intake event, keep the com.fasterxml.jackson.annotation package Jackson 3 shares with Jackson 2. Selection uses `JsonProperty` in this file.

## Training

1. What is `Selection` responsible for?
2. Which methods does `Selection` expose?
3. Which project types use `Selection`?

### Answers

1. The alternative code chose.
2. `of`, `none`.
3. [AssuranceBoard](../../adapter/assurance/AssuranceBoard.md), [AssuranceSteps](../../adapter/graph/AssuranceSteps.md), [AssuredRoute](../../adapter/graph/AssuredRoute.md) and [DesignOutputs](../design/DesignOutputs.md).
