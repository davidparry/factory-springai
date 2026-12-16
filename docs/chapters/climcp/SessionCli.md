# SessionCli

Package `com.davidparry.factory.climcp`. Source: [factory-cli-mcp/src/main/java/com/davidparry/factory/climcp/SessionCli.java](../../../factory-cli-mcp/src/main/java/com/davidparry/factory/climcp/SessionCli.java).

## The type

Runs one program with its working directory fixed to the session folder this process was given. A path argument, including one reached through a symbolic link, has to stay inside that folder. A shell is refused, because a shell string can name a path the argument check would not see as a single path. Each output stream keeps its first `MAX_OUTPUT_BYTES`; the rest is read and dropped, so the program can finish, and the kept text ends with how much was dropped.

Public surface:

- `static SessionCli local(String envRoot)`: The session directory `envRoot` names.
- `Path root()`: The only directory this process may run a command in.
- `String run(String command, List<String> arguments)`: Runs `command` inside `root()`.

## Training

1. What is `SessionCli` responsible for?
2. Which methods does `SessionCli` expose?
3. What does the test `aCommandRunsInsideTheSessionDirectoryAndNowhereElse` cover?

### Answers

1. Runs one program with its working directory fixed to the session folder this process was given.
2. `local`, `root`, `run`.
3. `aCommandRunsInsideTheSessionDirectoryAndNowhereElse` in [factory-cli-mcp/src/test/java/com/davidparry/factory/climcp/SessionCliTest.java](../../../factory-cli-mcp/src/test/java/com/davidparry/factory/climcp/SessionCliTest.java) is the first test of `SessionCli`. It exercises the behavior named by that method: a command runs inside the session directory and nowhere else. Other tests in that file: `aSymlinkThatLeavesTheSessionIsRefused`, `aShellAndAProgramOutsideTheSessionAreRefused`, `aRelativePathInsideTheSessionIsAllowed`, `aFlagThatNamesAFileInsideTheSessionIsAllowed`, `aBlankCommandOrACommandWithASpaceIsRefused`, `aMissingSessionDirectoryAndAFileInItsPlaceAreRefused`, `aNonZeroExitKeepsTheErrorTextAndAnEmptyErrorKeepsTheOutput`, `outputPastTheCapIsDroppedWhileTheProgramRunsToItsEnd`, `outputAtTheCapIsKeptWhole`, `theWorkingDirectoryPassedToTheProcessIsTheSessionDirectory`, `aMissingProgramIsRefused`, `aCommandThatRunsTooLongIsStopped`, `anInterruptedCommandIsRefused`, `aStreamThatCannotBeReadIsRefused`, `theToolRefusesAMissingDirectoryAndRunsInsideTheOneItWasGiven`.
