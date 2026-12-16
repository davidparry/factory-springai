# ReviewModelJarsIT

Integration suite in `factory-app`, package `com.davidparry.factory.live`. Source: [factory-app/src/integration/java/com/davidparry/factory/live/ReviewModelJarsIT.java](../../../../factory-app/src/integration/java/com/davidparry/factory/live/ReviewModelJarsIT.java).

## The suite

The readiness review and the traceability report on the judge as `application.yml` ships it, inside this JVM: the golden set a model passes before it may judge. Every other test reads `src/test/resources/config/application.yml` too, which moves the judge to Ollama, so this one reads only the application's own configuration.

Annotations: `@SpringBootTest(properties = { "spring.config.location=classpath:/", "factory.canary.enabled=false" })`, `@Timeout(value = 30, unit = TimeUnit.MINUTES)`.

How it runs: `mvn verify -Pmodeljars` runs it: that profile's failsafe run includes `**/*ModelJarsIT.java`. The live judge, the input screen and their tokenizers, on models ModelJars runs inside the test JVM.

Tests:

- `theJudgeRunsInsideTheJvmOnAMarkerThatAgreesWithItsProfile`: The judge runs inside the jvm on a marker that agrees with its profile.
- `aCompleteStoryIsReady`: A complete story is ready.
- `anUndefinedRetentionPeriodNeedsClarificationAndIsNamedAsMissing`: An undefined retention period needs clarification and is named as missing.
- `contradictoryCriteriaAreNeverReady`: Contradictory criteria are never ready.
- `theReviewIsWrittenToTheBoardAndReported`: The review is written to the board and reported.
- `theTraceabilityReportListsTheIdsTheDraftCites`: The traceability report lists the ids the draft cites.

Helpers it uses:

- [GoldenSet](../../../../factory-app/src/integration/java/com/davidparry/factory/live/GoldenSet.java): The requirements a judge must separate the way `readiness.feature` expects before it may judge: a complete story, one missing a value, and one that contradicts itself.

## Training

1. What does `ReviewModelJarsIT` prove?
2. Which tests does `ReviewModelJarsIT` run?
3. How do you run `ReviewModelJarsIT`?

### Answers

1. The readiness review and the traceability report on the judge as `application.yml` ships it, inside this JVM: the golden set a model passes before it may judge.
2. `theJudgeRunsInsideTheJvmOnAMarkerThatAgreesWithItsProfile`, `aCompleteStoryIsReady`, `anUndefinedRetentionPeriodNeedsClarificationAndIsNamedAsMissing`, `contradictoryCriteriaAreNeverReady`, `theReviewIsWrittenToTheBoardAndReported`, `theTraceabilityReportListsTheIdsTheDraftCites`.
3. `mvn verify -Pmodeljars` runs it: that profile's failsafe run includes `**/*ModelJarsIT.java`. The live judge, the input screen and their tokenizers, on models ModelJars runs inside the test JVM.
