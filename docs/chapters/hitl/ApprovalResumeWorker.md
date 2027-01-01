# ApprovalResumeWorker

Package `com.davidparry.factory.hitl`. Source: [factory-app/src/main/java/com/davidparry/factory/hitl/ApprovalResumeWorker.java](../../../factory-app/src/main/java/com/davidparry/factory/hitl/ApprovalResumeWorker.java).

## The type

Discovers unanswered resume intents independently of HTTP traffic and intake.

Public surface:

- `ApprovalResumeWorker(ApprovalResumeCoordinator coordinator)`
- `void start()`
- `void stop()`
- `boolean isRunning()`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **SLF4J.** The logging API. Adapters log. The domain does not. ApprovalResumeWorker uses `Logger` in this file.
- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. ApprovalResumeWorker implements `SmartLifecycle`.

## Training

1. What is `ApprovalResumeWorker` responsible for?
2. Which methods does `ApprovalResumeWorker` expose?
3. Which project types use `ApprovalResumeWorker`?

### Answers

1. Discovers unanswered resume intents independently of HTTP traffic and intake.
2. `start`, `stop`, `isRunning`.
3. [HitlApiConfig](HitlApiConfig.md).
