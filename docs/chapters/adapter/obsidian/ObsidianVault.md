# ObsidianVault

Package `com.davidparry.factory.adapter.obsidian`. Source: [backends/factory-obsidian/src/main/java/com/davidparry/factory/adapter/obsidian/ObsidianVault.java](../../../../backends/factory-obsidian/src/main/java/com/davidparry/factory/adapter/obsidian/ObsidianVault.java).

## The type

The factory's folder in a vault: a folder of notes per context, an folder with a folder of notes per agent, and a `.factory` folder, hidden from Obsidian, for the factory's own files: the write lock, the id counter and the last access times.

Package-private and protected members:

- `String NOTE = ".md"`
- `String EPISODES = "_episodes"`: The folder of episodes, which no context folder is named, since none starts with an underscore.
- `Path folder()`
- `void open()`: Creates the folders if they are missing; every call that touches the vault starts here.
- `<T> T exclusively(Work<T> work)`: Runs `work` while holding this JVM's lock on the folder and the cross-process file lock.
- `Path contextFolder(ContextId context)`
- `Path episodeFolder(AgentId agent)`: The folder of an agent's episodes, named as a context's folder is.
- `List<Path> contextFolders()`: The context folders, each a folder of the factory's folder whose name does not start with a dot, other than the folder of episodes.
- `List<Path> notes(Path contextFolder)`: The notes in a context folder, none when the folder does not exist yet.
- `Path accessFile(Path contextFolder)`
- `OptionalLong nextId()`: The next id to assign, or empty when the counter is missing or holds no positive whole number.
- `void nextId(long next)`
- `void write(Path target, String content)`: Writes `content` to `target` in one step, creating its folder if needed.
- `static String folderName(ContextId context)`: The folder a context's notes live in: the id itself when it is already a plain folder name, otherwise a readable slug of it and eight hex digits of its SHA-256, so two ids that slug alike still get folders of their own.

## Training

1. What is `ObsidianVault` responsible for?
2. Which package-private or protected methods does `ObsidianVault` declare?
3. What does the test `aContextIdThatIsAlreadyAPlainFolderNameIsUsedAsItIs` cover?

### Answers

1. The factory's folder in a vault: a folder of notes per context, an folder with a folder of notes per agent, and a `.factory` folder, hidden from Obsidian, for the factory's own files: the write lock, the id counter and the last access times.
2. `folder`, `open`, `exclusively`, `contextFolder`, `episodeFolder`, `contextFolders`, `notes`, `accessFile`, `nextId`, `write`, `folderName`.
3. `aContextIdThatIsAlreadyAPlainFolderNameIsUsedAsItIs` in [backends/factory-obsidian/src/test/java/com/davidparry/factory/adapter/obsidian/ObsidianVaultTest.java](../../../../backends/factory-obsidian/src/test/java/com/davidparry/factory/adapter/obsidian/ObsidianVaultTest.java) is the first test of `ObsidianVault`. It exercises the behavior named by that method: a context id that is already a plain folder name is used as it is. Other tests in that file: `anyOtherIdBecomesASlugAndAHashOfIt`, `theSlugKeepsTheIdReadable`, `idsThatSlugAlikeStillGetFoldersOfTheirOwn`, `theCounterIsEmptyUntilWrittenAndWhenItHoldsNoPositiveNumber`, `aWriteReplacesTheFileWholeAndLeavesNoTemporaryFileBehind`, `aWriteThatCannotMoveIntoPlaceLeavesNoTemporaryFileBehind`, `contextFoldersAreTheVisibleFoldersButTheEpisodes`, `anAgentsEpisodesHaveAFolderNamedAsAContextsIs`, `notesAreTheVisibleMarkdownFiles`, `exclusiveWorkReturnsItsResultAndReleasesTheLock`, `accessTimesLiveInTheFactorysOwnFolder`.
