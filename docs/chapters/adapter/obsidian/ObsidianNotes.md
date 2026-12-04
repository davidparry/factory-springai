# ObsidianNotes

Package `com.davidparry.factory.adapter.obsidian`. Source: [backends/factory-obsidian/src/main/java/com/davidparry/factory/adapter/obsidian/ObsidianNotes.java](../../../../backends/factory-obsidian/src/main/java/com/davidparry/factory/adapter/obsidian/ObsidianNotes.java).

## The type

A DICE proposition as an Obsidian note: YAML properties between two `---` lines, which Obsidian shows as the note's properties, then the statement as the note's body, exactly as it was stated.

Package-private and protected members:

- `String FENCE = "---"`
- `String ID = "factory-id"`
- `String CONTEXT = "factory-context"`
- `String STATUS = "factory-status"`
- `String CONFIDENCE = "factory-confidence"`
- `String IMPORTANCE = "factory-importance"`
- `String DECAY = "factory-decay"`
- `String LEVEL = "factory-level"`
- `String PINNED = "factory-pinned"`
- `String CREATED = "factory-created"`
- `String REVISED = "factory-revised"`
- `String DICE = "factory-dice"`
- `static String write(Proposition proposition)`: The note for `proposition`; its body is the text followed by one line break.
- `static Proposition read(String note)`: The proposition a note holds, with what a person changed in Obsidian.
- `static Proposition accessed(Proposition proposition, Instant at)`: `proposition` as last read at `at`.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Jackson.** Jackson 3's JsonMapper reads and writes the factory's JSON: the objects a context holds, intake messages, status notices and board events, DICE propositions in every store, a person's answers, and the summary a finished run is archived as. Its YAMLMapper writes and reads the properties at the top of each Obsidian note. Records bind through their canonical constructors; a stored context is read as a tree first, so each object's type name is checked before it is bound. ObsidianNotes uses `JacksonException` in this file.
- **DICE propositions.** One thing long-term memory holds: a statement with its context, confidence, decay, importance and status, and the entities it mentions. AnswerProposer and DecisionProposer make them from a completed run's answers and decisions, PropositionCodec writes them as JSON for the stores, and the admin API shows them. In `ObsidianNotes`: `EntityMention` in `write`; `Proposition` in `write`, `read`, `accessed`, `proposition` and `rebuilt`; `PropositionStatus` in `proposition`, `rebuilt` and `status`.

## Training

1. What is `ObsidianNotes` responsible for?
2. Which package-private or protected methods does `ObsidianNotes` declare?
3. What does the test `everyFieldComesBackExactly` cover?
4. Which Embabel pieces does `ObsidianNotes` use, and where?

### Answers

1. A DICE proposition as an Obsidian note: YAML properties between two `---` lines, which Obsidian shows as the note's properties, then the statement as the note's body, exactly as it was stated.
2. `write`, `read`, `accessed`.
3. `everyFieldComesBackExactly` in [backends/factory-obsidian/src/test/java/com/davidparry/factory/adapter/obsidian/ObsidianNotesTest.java](../../../../backends/factory-obsidian/src/test/java/com/davidparry/factory/adapter/obsidian/ObsidianNotesTest.java) is the first test of `ObsidianNotes`. It exercises the behavior named by that method: every field comes back exactly. Other tests in that file: `stringsYamlCouldMisreadStayStrings`, `theNoteShowsItsPropertiesThenTheStatementAsItsBody`, `propertiesEditedInObsidianCountAndTheRestKeepsWhatDiceWrote`, `propertiesLeftOutKeepWhatDiceWrote`, `aByteOrderMarkWindowsLineBreaksAndNoFinalLineBreakAreFine`, `readingAgainLaterKeepsEverythingButTheAccessTime`, `aNoteWithoutPropertiesIsRefused`, `aPropertyThatMakesNoPropositionIsNamedButNotQuoted`, `aPropositionDiceWouldNotMakeIsRefused`, `aNoteWithoutAStatementIsRefused`.
4. DICE propositions: `EntityMention` in `write`; `Proposition` in `write`, `read`, `accessed`, `proposition` and `rebuilt`; `PropositionStatus` in `proposition`, `rebuilt` and `status`.
