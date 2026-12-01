# ReviewOllamaIT

Integration suite in `factory-app`, package `com.davidparry.factory.live`. Source: [factory-app/src/integration/java/com/davidparry/factory/live/ReviewOllamaIT.java](../../../../factory-app/src/integration/java/com/davidparry/factory/live/ReviewOllamaIT.java).

## The suite

The readiness review, the traceability report, the component draft and the task plan on real models in the local Ollama runtime.

Annotations: `@SpringBootTest`, `@Timeout(value = 5, unit = TimeUnit.MINUTES)`.

How it runs: `mvn verify -Pollama` runs it: that profile's failsafe run includes `**/*OllamaIT.java`. Live review on real models in the local Ollama runtime.

Tests:

- `ollamaAgreesWithBothProfiles`: Ollama agrees with both profiles.
- `aCompleteStoryIsReady`: A complete story is ready.
- `anUndefinedRetentionPeriodNeedsClarificationAndIsNamedAsMissing`: An undefined retention period needs clarification and is named as missing.
- `contradictoryCriteriaAreNeverReady`: Contradictory criteria are never ready.
- `theReviewIsWrittenToTheBoardAndReported`: The review is written to the board and reported.
- `theTraceabilityReportListsTheIdsTheDraftCites`: The traceability report lists the ids the draft cites.
- `eachTaskHasItsOwnIdAndCitesAnIdTheDraftCites`: Each task has its own id and cites an id the draft cites.
- `theDesignDraftNamesTheAuditComponentTheStoryAsksFor`: The design draft names the audit component the story asks for.

Helpers it uses:

- [GoldenSet](../../../../factory-app/src/integration/java/com/davidparry/factory/live/GoldenSet.java): The requirements a judge must separate the way `readiness.feature` expects before it may judge: a complete story, one missing a value, and one that contradicts itself.
- [LocalOllama](../../../../factory-app/src/integration/java/com/davidparry/factory/testsupport/LocalOllama.java): The Ollama runtime on this machine, for the opt-in live suite.

## Training

1. What does `ReviewOllamaIT` prove?
2. Which tests does `ReviewOllamaIT` run?
3. How do you run `ReviewOllamaIT`?

### Answers

1. The readiness review, the traceability report, the component draft and the task plan on real models in the local Ollama runtime.
2. `ollamaAgreesWithBothProfiles`, `aCompleteStoryIsReady`, `anUndefinedRetentionPeriodNeedsClarificationAndIsNamedAsMissing`, `contradictoryCriteriaAreNeverReady`, `theReviewIsWrittenToTheBoardAndReported`, `theTraceabilityReportListsTheIdsTheDraftCites`, `eachTaskHasItsOwnIdAndCitesAnIdTheDraftCites`, `theDesignDraftNamesTheAuditComponentTheStoryAsksFor`.
3. `mvn verify -Pollama` runs it: that profile's failsafe run includes `**/*OllamaIT.java`. Live review on real models in the local Ollama runtime.
