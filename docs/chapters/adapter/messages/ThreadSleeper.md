# ThreadSleeper

Package `com.davidparry.factory.adapter.messages`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/messages/ThreadSleeper.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/messages/ThreadSleeper.java).

## The type

The `Sleeper` behind the intake poller's waits and the inbox notifier's retry pauses: it pauses the calling thread. An interrupt keeps the thread's interrupt flag and fails the pause, instead of cutting it short silently.

Public surface:

- `void sleep(Duration pause)`

## Training

1. What is `ThreadSleeper` responsible for?
2. Which methods does `ThreadSleeper` expose?
3. What does the test `noPauseReturnsAtOnceEvenWhenInterrupted` cover?

### Answers

1. The `Sleeper` behind the intake poller's waits and the inbox notifier's retry pauses: it pauses the calling thread.
2. `sleep`.
3. `noPauseReturnsAtOnceEvenWhenInterrupted` in [factory-core/src/test/java/com/davidparry/factory/adapter/messages/ThreadSleeperTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/messages/ThreadSleeperTest.java) is the first test of `ThreadSleeper`. It exercises the behavior named by that method: no pause returns at once even when interrupted. Other tests in that file: `aPauseLastsAtLeastAsLongAsAsked`, `anInterruptedPauseFailsAndKeepsTheInterrupt`.
