# ReviewModelJarsIT

Integration suite in `factory-app`, package `com.davidparry.factory.live`. Source: [factory-app/src/integration/java/com/davidparry/factory/live/ReviewModelJarsIT.java](../../../../factory-app/src/integration/java/com/davidparry/factory/live/ReviewModelJarsIT.java).

## The suite

The readiness review and the traceability report on the judge as `application.yml` ships it, inside this JVM: the golden set a model passes before it may judge. Every other test reads `src/test/resources/config/application.yml` too, which moves the judge to Ollama, so this one reads only the application's own configuration, with a run owner, no embedding model to download, and design's provider refused so that no call leaves the machine.

Annotations: `@SpringBootTest(properties = { "spring.config.location=classpath:/", "factory.governance.owner=live-suite", "embabel.agent.platform.models.onnx.embeddings.enabled=false" })`, `@Timeout(value = 30, unit = TimeUnit.MINUTES)`.

How it runs: `mvn verify -Pmodeljars` runs it: that profile's failsafe run includes `**/*ModelJarsIT.java`. The live judge, the input screen and their tokenizers, on models ModelJars runs inside the test JVM.

Tests:

- `theJudgeRunsInsideTheJvm`: The judge runs inside the jvm.
- `aCompleteStoryIsReady`: A complete story is ready.
- `anUndefinedRetentionPeriodNeedsClarificationAndIsNamedAsMissing`: An undefined retention period needs clarification and is named as missing.
- `contradictoryCriteriaAreNeverReady`: Contradictory criteria are never ready.
- `theReviewIsWrittenToTheBlackboardAndReported`: A run of the story that leaves its retention period open: the judge's verdict and its attempt are on the run's blackboard while it waits for the answer, and the one call in this JVM is timed and its tokens counted.
- `theTraceabilityReportListsTheIdsTheDraftCites`: The traceability report lists the ids the draft cites.

Helpers it uses:

- [LiveSteps](../../../../factory-app/src/integration/java/com/davidparry/factory/live/LiveSteps.java): One step of the factory pass outside a run, on its agent's models: the step's templates with the values a run gives them, sent on the runner `AgentPack.runner` opens in an Embabel operation context of its own, as `RoleStepModels` and `PassSteps` send a run's step.
- [Unreachable](../../../../factory-app/src/integration/java/com/davidparry/factory/testsupport/Unreachable.java): A provider address on this machine that refuses every connection, so a test can run with a provider down without a key or a request leaving the machine.

## Training

1. What does `ReviewModelJarsIT` prove?
2. Which tests does `ReviewModelJarsIT` run?
3. How do you run `ReviewModelJarsIT`?

### Answers

1. The readiness review and the traceability report on the judge as `application.yml` ships it, inside this JVM: the golden set a model passes before it may judge.
2. `theJudgeRunsInsideTheJvm`, `aCompleteStoryIsReady`, `anUndefinedRetentionPeriodNeedsClarificationAndIsNamedAsMissing`, `contradictoryCriteriaAreNeverReady`, `theReviewIsWrittenToTheBlackboardAndReported`, `theTraceabilityReportListsTheIdsTheDraftCites`.
3. `mvn verify -Pmodeljars` runs it: that profile's failsafe run includes `**/*ModelJarsIT.java`. The live judge, the input screen and their tokenizers, on models ModelJars runs inside the test JVM.
