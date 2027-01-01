# ConfinedSecurityScanner

Package `com.davidparry.factory.adapter.assurance`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/assurance/ConfinedSecurityScanner.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/assurance/ConfinedSecurityScanner.java).

## The type

Standalone security review of one repository. The location is confined the same way `ApplicationSources` confines an application, then `security_inspect` runs on a spec server rooted there. A refused location is an `IllegalArgumentException`.

Public surface:

- `ConfinedSecurityScanner(ApplicationSources sources, StdioSpecClient spec)`
- `SecurityEvidence scan(String repository)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **MCP Java SDK.** The Model Context Protocol, client and server. The factory calls clone_repository on the local git server for the checkout the catalog tools then write, and factory-spec-mcp serves each checkout's catalog tools on the SDK's own stdio server, without Spring. ConfinedSecurityScanner uses `McpSyncClient` in this file.

## Training

1. What is `ConfinedSecurityScanner` responsible for?
2. Which methods does `ConfinedSecurityScanner` expose?
3. What does the test `aConfinedDirectoryIsScannedAndARefusedLocationIsRejected` cover?

### Answers

1. Standalone security review of one repository.
2. `scan`.
3. `aConfinedDirectoryIsScannedAndARefusedLocationIsRejected` in [factory-core/src/test/java/com/davidparry/factory/adapter/assurance/ConfinedSecurityScannerTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/assurance/ConfinedSecurityScannerTest.java) is the first test of `ConfinedSecurityScanner`. It exercises the behavior named by that method: a confined directory is scanned and a refused location is rejected. Other tests in that file: `aServerThatDoesNotStartOrARefusedScanIsANote`.
