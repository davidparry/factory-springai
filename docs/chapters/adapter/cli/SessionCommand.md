# SessionCommand

Package `com.davidparry.factory.adapter.cli`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/cli/SessionCommand.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/cli/SessionCommand.java).

## The type

Runs one program in the session directory the command server was started with.

Annotations: `@FunctionalInterface`.

Public surface:

- `String run(String command, List<String> arguments)`

## Training

1. What is `SessionCommand` responsible for?
2. Which methods does `SessionCommand` expose?
3. Which project types use `SessionCommand`?

### Answers

1. Runs one program in the session directory the command server was started with.
2. `run`.
3. [CliSessions](CliSessions.md) and [StdioCliClient](StdioCliClient.md).
