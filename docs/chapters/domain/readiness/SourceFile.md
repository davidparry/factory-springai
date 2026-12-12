# SourceFile

Package `com.davidparry.factory.domain.readiness`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/readiness/SourceFile.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/readiness/SourceFile.java).

## The type

One file that counts toward an area's source fingerprint: its path relative to the checkout, using `/`, the SHA-256 of its bytes, and the public type it declares when one was found in its opening lines. `typeName` is empty when the file declares none.

Public surface:

- `SourceFile(String path, String blobHash, String typeName)`

## Training

1. What is `SourceFile` responsible for?
2. How is a `SourceFile` constructed?
3. Which project types use `SourceFile`?

### Answers

1. One file that counts toward an area's source fingerprint: its path relative to the checkout, using `/`, the SHA-256 of its bytes, and the public type it declares when one was found in its opening lines.
2. `SourceFile(String path, String blobHash, String typeName)`
3. [ArchitectureFiles](../../adapter/readiness/ArchitectureFiles.md) and [ArchitectureLayout](ArchitectureLayout.md).
