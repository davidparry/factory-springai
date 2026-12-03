# ObsidianVault

Package `com.davidparry.factory.adapter.obsidian`. Source: [backends/factory-obsidian/src/main/java/com/davidparry/factory/adapter/obsidian/ObsidianVault.java](../../../../backends/factory-obsidian/src/main/java/com/davidparry/factory/adapter/obsidian/ObsidianVault.java).

## The type

The factory's folder in a vault: a folder of notes per context, and a `.factory` folder, hidden from Obsidian, for the factory's own files: the write lock, the last access times and the embeddings.

Package-private and protected members:

- `String NOTE = ".md"`
- `Path folder()`
- `void open()`: Creates the folders if they are missing; every call that touches the vault starts here.
- `<T> T exclusively(Work<T> work)`: Runs `work` while holding this JVM's lock on the folder and the cross-process file lock.
- `Path contextFolder(String context)`
- `Path newNote(Path contextFolder, String id)`: Where a new note for the proposition `id` goes in `contextFolder`: named for the id, with a number after it when a file already takes that name, so a note a person left unreadable is never written over.
- `List<Path> contextFolders()`: The context folders, each a folder of the factory's folder whose name does not start with a dot.
- `List<Path> notes(Path contextFolder)`: The notes in a context folder, none when the folder does not exist yet.
- `Path accessFile(Path contextFolder)`
- `Path embeddingFile(Path contextFolder)`
- `void write(Path target, String content)`: Writes `content` to `target` in one step, creating its folder if needed.
- `boolean delete(Path target)`: Removes `target`, and says whether it was there.
- `static String fileName(String id)`: The file or folder name an id takes: the id itself when it is already a plain name, otherwise a readable slug of it and eight hex digits of its SHA-256, so two ids that slug alike still get names of their own.

## Training

1. What is `ObsidianVault` responsible for?
2. Which package-private or protected methods does `ObsidianVault` declare?
3. What does the test `anIdThatIsAlreadyAPlainFileNameIsUsedAsItIs` cover?

### Answers

1. The factory's folder in a vault: a folder of notes per context, and a `.factory` folder, hidden from Obsidian, for the factory's own files: the write lock, the last access times and the embeddings.
2. `folder`, `open`, `exclusively`, `contextFolder`, `newNote`, `contextFolders`, `notes`, `accessFile`, `embeddingFile`, `write`, `delete`, `fileName`.
3. `anIdThatIsAlreadyAPlainFileNameIsUsedAsItIs` in [backends/factory-obsidian/src/test/java/com/davidparry/factory/adapter/obsidian/ObsidianVaultTest.java](../../../../backends/factory-obsidian/src/test/java/com/davidparry/factory/adapter/obsidian/ObsidianVaultTest.java) is the first test of `ObsidianVault`. It exercises the behavior named by that method: an id that is already a plain file name is used as it is. Other tests in that file: `anyOtherIdBecomesASlugAndAHashOfIt`, `theSlugKeepsTheIdReadable`, `idsThatSlugAlikeStillGetNamesOfTheirOwn`, `aWriteReplacesTheFileWholeAndLeavesNoTemporaryFileBehind`, `aWriteThatCannotMoveIntoPlaceLeavesNoTemporaryFileBehind`, `aDeleteSaysWhetherTheFileWasThere`, `contextFoldersAreTheVisibleFolders`, `notesAreTheVisibleMarkdownFiles`, `exclusiveWorkReturnsItsResultAndReleasesTheLock`, `notesGoInTheirContextsFolderAndTheFactorysOwnFilesInAHiddenOne`, `aNewNoteNeverTakesTheNameOfAFileAlreadyThere`.
