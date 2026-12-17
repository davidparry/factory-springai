# ObsidianNotes

Package `com.davidparry.factory.adapter.obsidian`. Source: [backends/factory-obsidian/src/main/java/com/davidparry/factory/adapter/obsidian/ObsidianNotes.java](../../../../backends/factory-obsidian/src/main/java/com/davidparry/factory/adapter/obsidian/ObsidianNotes.java).

## The type

A proposition as an Obsidian note: YAML properties between two `---` lines, which Obsidian shows as the note's properties, then the statement as the note's body, exactly as it was stated. An episode is a note the same way, with its summary as the body and its lesson as a property.

Package-private and protected members:

- `String FENCE = "---"`
- `String ID = "factory-id"`
- `String CONTEXT = "factory-context"`
- `String SUBJECT = "factory-subject"`
- `String TYPE = "factory-type"`
- `String STATUS = "factory-status"`
- `String CONFIDENCE = "factory-confidence"`
- `String IMPORTANCE = "factory-importance"`
- `String DECAY = "factory-decay"`
- `String LEVEL = "factory-level"`
- `String PINNED = "factory-pinned"`
- `String REINFORCED = "factory-reinforced"`
- `String PRODUCER = "factory-producer"`
- `String CREATED = "factory-created"`
- `String REVISED = "factory-revised"`
- `String SOURCES = "factory-sources"`
- `String AUTHORITY = "factory-authority"`
- `String VALID_FROM = "factory-valid-from"`
- `String VALID_TO = "factory-valid-to"`
- `String ORIGINS = "factory-origins"`
- `String TENANT = "factory-tenant"`
- `String FACTORY = "factory-factory"`
- `String PROJECT = "factory-project"`
- `String REPOSITORY = "factory-repository"`
- `String AGENT = "factory-agent"`
- `String CONTRACT_VERSION = "factory-contract-version"`
- `String WORK = "factory-work"`
- `String STEP = "factory-step"`
- `String FIRST_ATTEMPT = "factory-first-attempt"`
- `String LAST_ATTEMPT = "factory-last-attempt"`
- `String OUTCOME = "factory-outcome"`
- `String FAILURE_CLASS = "factory-failure-class"`
- `String EVIDENCE = "factory-evidence"`
- `String LESSON = "factory-lesson"`
- `String CONTEXTS = "factory-contexts"`
- `String ENDED = "factory-ended"`
- `static String write(Proposition proposition)`: The note for `proposition`; its body is the text followed by one line break.
- `static Proposition read(String note)`: The proposition a note holds.
- `static String write(Episode episode)`: The note for `episode`; its body is the summary followed by one line break.
- `static Episode readEpisode(String note)`: The episode a note holds.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Jackson.** Jackson 3's JsonMapper reads and writes the factory's JSON: board payloads, intake messages, status notices and board events, the Redis store's documents, the JDBC store's proposition sources, and model replies. Its YAMLMapper writes and reads the properties at the top of each Obsidian note. Records bind through their canonical constructors; a body that is checked or edited in place, such as a reply against its schema or an Ollama request, is read as a tree. Its annotations, such as @JsonInclude on a status notice and @JsonIgnoreProperties on an intake event, keep the com.fasterxml.jackson.annotation package Jackson 3 shares with Jackson 2. ObsidianNotes uses `JacksonException` in this file.

## Training

1. What is `ObsidianNotes` responsible for?
2. Which package-private or protected methods does `ObsidianNotes` declare?
3. What does the test `everyFieldComesBackExactly` cover?

### Answers

1. A proposition as an Obsidian note: YAML properties between two `---` lines, which Obsidian shows as the note's properties, then the statement as the note's body, exactly as it was stated.
2. `write`, `read`, `readEpisode`.
3. `everyFieldComesBackExactly` in [backends/factory-obsidian/src/test/java/com/davidparry/factory/adapter/obsidian/ObsidianNotesTest.java](../../../../backends/factory-obsidian/src/test/java/com/davidparry/factory/adapter/obsidian/ObsidianNotesTest.java) is the first test of `ObsidianNotes`. It exercises the behavior named by that method: every field comes back exactly. Other tests in that file: `stringsYamlCouldMisreadStayStrings`, `theNoteShowsTheAuthorityWhenItHeldAndOnlyTheOriginGroupsThatAreNotTheSourceItself`, `aNoteWrittenBeforeAuthorityAndValidityTakesItsProducersAndHoldsSinceItWasCreated`, `theNoteShowsItsPropertiesThenTheStatementAsItsBody`, `propertiesObsidianRewroteAreStillRead`, `aByteOrderMarkWindowsLineBreaksAndNoSourcesAreFine`, `aNoteWithoutPropertiesIsRefused`, `aPropertyThatMakesNoPropositionIsNamedButNotQuoted`, `aNoteWithoutAStatementIsRefused`, `anEpisodeComesBackExactlyWithItsSummaryAsTheBody`, `episodePropertiesObsidianRewroteAreStillRead`, `aPropertyThatMakesNoEpisodeIsNamedButNotQuoted`, `anEpisodeNoteWithoutASummaryIsRefused`.
