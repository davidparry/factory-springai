# Manifests

Package `com.davidparry.factory.specmcp.project`. Source: [factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/project/Manifests.java](../../../../factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/project/Manifests.java).

## The type

What a unit declares, read the way its ecosystem's manifest format says: a POM, a Gradle build, a `package.json`, or files matched by name whose patterns each name one dependency.

Package-private and protected members:

- `static Declared declared(ProjectTree tree, Ecosystem ecosystem, String dir, String root)`: What the unit of `ecosystem` at `dir` declares, in the build rooted at `root`.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Jackson.** Jackson 3's JsonMapper reads and writes the factory's JSON: board payloads, intake messages, status notices and board events, the Redis store's documents, the JDBC store's proposition sources, and model replies. Its YAMLMapper writes and reads the properties at the top of each Obsidian note. Records bind through their canonical constructors; a body that is checked or edited in place, such as a reply against its schema or an Ollama request, is read as a tree. Its annotations, such as @JsonInclude on a status notice and @JsonIgnoreProperties on an intake event, keep the com.fasterxml.jackson.annotation package Jackson 3 shares with Jackson 2. Manifests uses `JacksonException` in this file.

## Training

1. What is `Manifests` responsible for?
2. Which package-private or protected methods does `Manifests` declare?
3. What does the test `packageJsonDeclaresEachSectionsPackagesAndItsWorkspaces` cover?

### Answers

1. What a unit declares, read the way its ecosystem's manifest format says: a POM, a Gradle build, a `package.json`, or files matched by name whose patterns each name one dependency.
2. `declared`.
3. `packageJsonDeclaresEachSectionsPackagesAndItsWorkspaces` in [factory-spec-mcp/src/test/java/com/davidparry/factory/specmcp/project/ManifestsTest.java](../../../../factory-spec-mcp/src/test/java/com/davidparry/factory/specmcp/project/ManifestsTest.java) is the first test of `Manifests`. It exercises the behavior named by that method: package json declares each sections packages and its workspaces. Other tests in that file: `patternManifestsNameOneDependencyPerMatchInTheFilesTheyList`, `dotnetProjectsAreMatchedByGlob`, `mavenAndGradleUnitsAreReadByTheirOwnReaders`, `aDependencyMatchesByCoordinateOrGroupAndReadsAsEvidence`.
