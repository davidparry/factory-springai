# ImprovementSignal

Package `com.davidparry.factory.adapter.improvement`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/improvement/ImprovementSignal.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/improvement/ImprovementSignal.java).

## The type

Wakes the improvement worker early. The pending row is the queue; this only shortens the wait. A wake that fails does not lose the pass.

Public surface:

- `void wake()`: Lets a waiting worker poll immediately.
- `void await(java.time.Duration pause)`: Waits up to `pause` for a `wake`, or returns at once when interrupted.

## Training

1. What is `ImprovementSignal` responsible for?
2. Which methods does `ImprovementSignal` expose?
3. What does the test `anInterruptedWaitReturnsAtOnceAndKeepsTheInterrupt` cover?

### Answers

1. Wakes the improvement worker early.
2. `wake`, `await`.
3. `anInterruptedWaitReturnsAtOnceAndKeepsTheInterrupt` in [factory-core/src/test/java/com/davidparry/factory/adapter/improvement/ImprovementSignalTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/improvement/ImprovementSignalTest.java) is the first test of `ImprovementSignal`. It exercises the behavior named by that method: an interrupted wait returns at once and keeps the interrupt.
