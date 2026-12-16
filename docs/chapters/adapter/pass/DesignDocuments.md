# DesignDocuments

Package `com.davidparry.factory.adapter.pass`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/pass/DesignDocuments.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/pass/DesignDocuments.java).

## The type

Writes a technical design document into the surveyed application's `design` directory. The survey itself stays read-only; this is the one file the technical design step adds, and only when the design adds behavior the survey does not already contain.

Public surface:

- `static void write(Path root, String text)`: Writes `text` to `design/technical-design.md` under `root`.

## Training

1. What is `DesignDocuments` responsible for?
2. Which methods does `DesignDocuments` expose?
3. Which project types use `DesignDocuments`?

### Answers

1. Writes a technical design document into the surveyed application's `design` directory.
2. `write`.
3. [PassSteps](PassSteps.md).
