# Chapters

Build tool in `factory-app`, a single-file Java program that `java` runs from source. Source: [factory-app/src/docs/Chapters.java](../../../../factory-app/src/docs/Chapters.java).

## The tool

Generates the book's pages from the code: a chapter under `docs/chapters` for every project type, agent pack, Maven module, project file, integration suite and build tool, the chapters index, the book's sidebar and the project rows of the component catalog. A chapter's prose is its source's own comment: a type's Javadoc, read with javac's own parser, a POM's description, a file's header comment, a feature's description. So a correction belongs in the source, and a project file that no chapter covers fails the build, which names it.

How the build runs it: the `chapters` execution of `exec-maven-plugin` runs it in the `package` phase of [factory-app/pom.xml](../../../../factory-app/pom.xml). Generates docs/chapters, docs/\_sidebar.md and the catalog's project rows from the sources.

Properties: `-Dchapters.skip` (default `false`) and `-Dchapters.mode` (default `write`).

## Training

1. What does `Chapters` do?
2. When does the build run `Chapters`?
3. Which properties control `Chapters`?

### Answers

1. Generates the book's pages from the code: a chapter under `docs/chapters` for every project type, agent pack, Maven module, project file, integration suite and build tool, the chapters index, the book's sidebar and the project rows of the component catalog.
2. The `chapters` execution of `exec-maven-plugin` runs it in the `package` phase of [factory-app/pom.xml](../../../../factory-app/pom.xml). Generates docs/chapters, docs/\_sidebar.md and the catalog's project rows from the sources.
3. `-Dchapters.skip` (default `false`) and `-Dchapters.mode` (default `write`).
