# IntakePoller

Package `com.davidparry.factory.adapter.messages`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/messages/IntakePoller.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/messages/IntakePoller.java).

## The type

Keeps the intake pump draining the run intake, at most 10 messages at a time, on one daemon thread until the context stops. An empty drain waits 200 ms before the next, and a failed one is logged and waits 500 ms.

Public surface:

- `IntakePoller(IntakePump pump, Sleeper sleeper)`
- `void start()`
- `void stop()`
- `boolean isRunning()`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **SLF4J.** The logging API. Adapters log. The domain does not. IntakePoller uses `Logger` in this file.
- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. IntakePoller implements `SmartLifecycle`.

## Training

1. What is `IntakePoller` responsible for?
2. Which methods does `IntakePoller` expose?
3. What does the test `aFailedPollWaitsLongerThanAnEmptyOne` cover?

### Answers

1. Keeps the intake pump draining the run intake, at most 10 messages at a time, on one daemon thread until the context stops.
2. `start`, `stop`, `isRunning`.
3. `aFailedPollWaitsLongerThanAnEmptyOne` in [factory-core/src/test/java/com/davidparry/factory/adapter/messages/IntakePollerTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/messages/IntakePollerTest.java) is the first test of `IntakePoller`. It exercises the behavior named by that method: a failed poll waits longer than an empty one. Other tests in that file: `aPollCutShortByStoppingEndsTheLoopWithoutAPause`, `stoppingAPollerThatNeverStartedIsHarmless`.
