# ClientProjects

Package `com.davidparry.factory.clientmcp`. Source: [factory-client-mcp/src/main/java/com/davidparry/factory/clientmcp/ClientProjects.java](../../../factory-client-mcp/src/main/java/com/davidparry/factory/clientmcp/ClientProjects.java).

## The type

The project URLs for a client. Each line of the file names one project as `prefix:name` and one https URL. A client id uses the letters before its first colon, and every project with that prefix is returned.

Public surface:

- `static ClientProjects load(BufferedReader reader)`: Reads the map.
- `String repositories(String clientId)`: The project URLs for `clientId`, one per line.

## Training

1. What is `ClientProjects` responsible for?
2. Which methods does `ClientProjects` expose?
3. What does the test `aPrefixKeepsEveryProjectAndARepeatedUrlOnce` cover?

### Answers

1. The project URLs for a client.
2. `load`, `repositories`.
3. `aPrefixKeepsEveryProjectAndARepeatedUrlOnce` in [factory-client-mcp/src/test/java/com/davidparry/factory/clientmcp/ClientProjectsTest.java](../../../factory-client-mcp/src/test/java/com/davidparry/factory/clientmcp/ClientProjectsTest.java) is the first test of `ClientProjects`. It exercises the behavior named by that method: a prefix keeps every project and a repeated url once. Other tests in that file: `aClientIdWithoutALetterPrefixIsRefused`, `aLineThatIsNotANamedHttpsProjectIsRefused`, `aFileThatCannotBeReadIsRefused`, `theClasspathFileAndAMissingOrUnreadableStream`, `theToolReturnsTheMappedProjectsAndRefusesAMissingMap`.
