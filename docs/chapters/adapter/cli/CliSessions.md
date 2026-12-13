# CliSessions

Package `com.davidparry.factory.adapter.cli`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/cli/CliSessions.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/cli/CliSessions.java).

## The type

One command server per server session. The directory is `<sandbox>/<session id>`, the same folder the session's checkouts use as their parent. The session id has to be one path segment, so a command cannot be aimed at another session's folder.

Public surface:

- `CliSessions(Path sandbox, Opener opener)`
- `static CliSessions start(String sandbox, String command, String jar)`: A session map whose opener starts the command server when `command` and `jar` are both set.
- `Path directory(WorkId work)`: The session folder, created when it is missing.
- `String run(WorkId work, String command, List<String> arguments)`: Runs `command` in the folder for `work`, starting that session's server once.

Nested interface `CliSessions.Opener`: Starts the command server for one session directory.

- `SessionCommand open(Path directory)`

## Training

1. What is `CliSessions` responsible for?
2. Which methods does `CliSessions` expose?
3. What does the test `theOpenerReceivesThatSessionDirectoryAndIsReused` cover?

### Answers

1. One command server per server session.
2. `start`, `directory`, `run`.
3. `theOpenerReceivesThatSessionDirectoryAndIsReused` in [factory-core/src/test/java/com/davidparry/factory/adapter/cli/CliSessionsTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/cli/CliSessionsTest.java) is the first test of `CliSessions`. It exercises the behavior named by that method: the opener receives that session directory and is reused. Other tests in that file: `aSessionIdThatIsNotOneSegmentIsRefused`, `aBlankCommandOrJarDoesNotStartAServer`.
