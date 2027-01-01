# SecurityInspector

Package `com.davidparry.factory.specmcp.project`. Source: [factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/project/SecurityInspector.java](../../../../factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/project/SecurityInspector.java).

## The type

What `security_inspect` reports: a bounded, deterministic scan of the project root. Build output, `.git`, `node_modules` and symbolic links are skipped. Secret values are redacted. ` critical` is used only for a private key block or an AWS-style access key.

Public surface:

- `SecurityInspector(Path root)`: The inspector of the project at `root`, a real path.
- `Map<String, Object> inspect()`: The summary and findings of this root.

## Training

1. What is `SecurityInspector` responsible for?
2. Which methods does `SecurityInspector` expose?
3. What does the test `anEmptyRootHasASummaryAndNoFindings` cover?

### Answers

1. What `security_inspect` reports: a bounded, deterministic scan of the project root.
2. `inspect`.
3. `anEmptyRootHasASummaryAndNoFindings` in [factory-spec-mcp/src/test/java/com/davidparry/factory/specmcp/project/SecurityInspectorTest.java](../../../../factory-spec-mcp/src/test/java/com/davidparry/factory/specmcp/project/SecurityInspectorTest.java) is the first test of `SecurityInspector`. It exercises the behavior named by that method: an empty root has a summary and no findings. Other tests in that file: `aPrivateKeyAndAnAwsKeyAreCriticalAndRedacted`, `credentialsConfigurationAuthLoggingExposureAndDependenciesAreReported`, `skippedTreesSymlinksAndOversizedFilesAreLeftOut`, `scansStopAtTheFileFindingAndSummaryLimits`, `aPlaceholderCredentialATestScopedLibraryAndAPublicKeyAreNotCritical`, `anUnclosedDependencyAndAMissingDirectoryDoNotStopTheScan`.
