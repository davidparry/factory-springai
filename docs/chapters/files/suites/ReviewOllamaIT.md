# ReviewOllamaIT

Integration suite in `factory-app`, package `com.davidparry.factory.live`. Source: [factory-app/src/integration/java/com/davidparry/factory/live/ReviewOllamaIT.java](../../../../factory-app/src/integration/java/com/davidparry/factory/live/ReviewOllamaIT.java).

## The suite

The readiness review, the traceability report, the component draft and the task plan on real models in the local Ollama runtime.

Annotations: `@SpringBootTest`, `@Timeout(value = 5, unit = TimeUnit.MINUTES)`.

How it runs: `mvn verify -Pollama` runs it: that profile's failsafe run includes `**/*OllamaIT.java`. Live review on real models in the local Ollama runtime.

Tests:

- `aCompleteStoryIsReady`: A complete story is ready.
- `anUndefinedRetentionPeriodNeedsClarificationAndIsNamedAsMissing`: An undefined retention period needs clarification and is named as missing.
- `contradictoryCriteriaAreNeverReady`: Contradictory criteria are never ready.
- `theReviewIsWrittenToTheBlackboardAndReported`: A run of the story that leaves its retention period open: the judge's verdict and its attempt are on the run's blackboard while it waits for the answer, and the one real call is timed and its tokens counted.
- `theTraceabilityReportListsTheIdsTheDraftCites`: The traceability report lists the ids the draft cites.
- `eachTaskHasItsOwnIdAndCitesAnIdTheDraftCites`: Each task has its own id and cites an id the draft cites.
- `theDesignDraftNamesTheAuditComponentTheStoryAsksFor`: The design draft names the audit component the story asks for.

Helpers it uses:

- [LiveSteps](../../../../factory-app/src/integration/java/com/davidparry/factory/live/LiveSteps.java): One step of the factory pass outside a run, on its agent's models: the step's templates with the values a run gives them, sent on the runner `AgentPack.runner` opens in an Embabel operation context of its own, as `RoleStepModels` and `PassSteps` send a run's step.
- [LocalOllama](../../../../factory-app/src/integration/java/com/davidparry/factory/testsupport/LocalOllama.java): The Ollama runtime on this machine, for the opt-in live suite.

## Training

1. What does `ReviewOllamaIT` prove?
2. Which tests does `ReviewOllamaIT` run?
3. How do you run `ReviewOllamaIT`?

### Answers

1. The readiness review, the traceability report, the component draft and the task plan on real models in the local Ollama runtime.
2. `aCompleteStoryIsReady`, `anUndefinedRetentionPeriodNeedsClarificationAndIsNamedAsMissing`, `contradictoryCriteriaAreNeverReady`, `theReviewIsWrittenToTheBlackboardAndReported`, `theTraceabilityReportListsTheIdsTheDraftCites`, `eachTaskHasItsOwnIdAndCitesAnIdTheDraftCites`, `theDesignDraftNamesTheAuditComponentTheStoryAsksFor`.
3. `mvn verify -Pollama` runs it: that profile's failsafe run includes `**/*OllamaIT.java`. Live review on real models in the local Ollama runtime.
