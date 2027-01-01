# HitlApiConfig

Package `com.davidparry.factory.hitl`. Source: [factory-app/src/main/java/com/davidparry/factory/hitl/HitlApiConfig.java](../../../factory-app/src/main/java/com/davidparry/factory/hitl/HitlApiConfig.java).

## The type

The HITL API's headers and problem details, and the shared worker for decisions from both APIs.

Annotations: `@Configuration(proxyBeanMethods = false)`.

Beans:

- `ApprovalResumeCoordinator approvalResumeCoordinator(MemoryStore memory, MemoryCodec codec, PassLocks locks, RunDriver runs, Executor executor)`
- `ApprovalResumeWorker approvalResumeWorker(ApprovalResumeCoordinator coordinator)`
- `HitlHeaders hitlHeaders()`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. HitlApiConfig uses `Qualifier` in this file.

## Training

1. What is `HitlApiConfig` responsible for?
2. Which beans does `HitlApiConfig` define?
3. What does the test `aFailedIndexReadDoesNotStopTheWorker` cover?

### Answers

1. The HITL API's headers and problem details, and the shared worker for decisions from both APIs.
2. `approvalResumeCoordinator`, `approvalResumeWorker`, `hitlHeaders`.
3. `aFailedIndexReadDoesNotStopTheWorker` in [factory-app/src/test/java/com/davidparry/factory/hitl/HitlApiConfigTest.java](../../../factory-app/src/test/java/com/davidparry/factory/hitl/HitlApiConfigTest.java) is the first test of `HitlApiConfig`. It exercises the behavior named by that method: a failed index read does not stop the worker. Other tests in that file: `bothAnswerApisHaveAWorkerThatResumesStoredDecisionsEvenWithIntakeOff`.
