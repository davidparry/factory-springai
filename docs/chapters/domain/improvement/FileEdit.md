# FileEdit

Package `com.davidparry.factory.domain.improvement`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/improvement/FileEdit.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/improvement/FileEdit.java).

## The type

One file a judgment proposes to write. The path is relative to the repository root and the content is the whole file.

Public surface:

- `FileEdit(String path, String content)`

## Training

1. What is `FileEdit` responsible for?
2. How is a `FileEdit` constructed?
3. What does the test `anEditNeedsAPathAndMayEmptyTheFile` cover?

### Answers

1. One file a judgment proposes to write.
2. `FileEdit(String path, String content)`
3. `anEditNeedsAPathAndMayEmptyTheFile` in [factory-core/src/test/java/com/davidparry/factory/domain/improvement/FileEditTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/improvement/FileEditTest.java) is the first test of `FileEdit`. It exercises the behavior named by that method: an edit needs a path and may empty the file.
