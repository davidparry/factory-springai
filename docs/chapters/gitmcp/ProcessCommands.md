# ProcessCommands

Package `com.davidparry.factory.gitmcp`. Source: [factory-git-mcp/src/main/java/com/davidparry/factory/gitmcp/ProcessCommands.java](../../../factory-git-mcp/src/main/java/com/davidparry/factory/gitmcp/ProcessCommands.java).

## The type

Runs `git` and `ssh` as the local user. An anonymous command turns credential helpers off and does not prompt, so a public read cannot use a stored password. A command that is not anonymous keeps the user's environment, including the SSH config. Each output stream keeps its first `MAX_OUTPUT_BYTES`; the rest is read and dropped, so the command can finish, and the kept text ends with how much was dropped.

Public surface:

- `ProcessCommands()`
- `GitWorkspace.CommandResult run(List<String> command, boolean anonymous)`

## Training

1. What is `ProcessCommands` responsible for?
2. Which methods does `ProcessCommands` expose?
3. What does the test `anAnonymousCommandTurnsPromptingOff` cover?

### Answers

1. Runs `git` and `ssh` as the local user.
2. `run`.
3. `anAnonymousCommandTurnsPromptingOff` in [factory-git-mcp/src/test/java/com/davidparry/factory/gitmcp/ProcessCommandsTest.java](../../../factory-git-mcp/src/test/java/com/davidparry/factory/gitmcp/ProcessCommandsTest.java) is the first test of `ProcessCommands`. It exercises the behavior named by that method: an anonymous command turns prompting off. Other tests in that file: `aFailingCommandKeepsItsErrorText`, `outputPastTheCapIsDroppedWhileTheCommandRunsToItsEnd`, `outputAtTheCapIsKeptWhole`, `aMissingCommandIsRefused`, `aCommandThatRunsTooLongIsStopped`, `anInterruptedCommandIsRefused`, `aStreamThatCannotBeReadIsRefused`.
