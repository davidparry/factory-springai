# Arrivals

Package `com.davidparry.factory.contract`. Source: [factory-test-contracts/src/main/java/com/davidparry/factory/contract/Arrivals.java](../../../factory-test-contracts/src/main/java/com/davidparry/factory/contract/Arrivals.java).

## The type

What a backend hands out over time, collected until enough has arrived or the wait is over.

Package-private and protected members:

- `static <T> List<T> collect(int count, Duration wait, IntFunction<List<T>> next)`: Asks `next` for as many as are still missing until `count` have arrived or `wait` has passed, and returns what arrived, which falls short of `count` only when the wait ran out.

## Training

1. What is `Arrivals` responsible for?
2. Which package-private or protected methods does `Arrivals` declare?
3. What does the test `whatIsStillMissingIsAskedForUntilEnoughHasArrived` cover?

### Answers

1. What a backend hands out over time, collected until enough has arrived or the wait is over.
2. `collect`.
3. `whatIsStillMissingIsAskedForUntilEnoughHasArrived` in [factory-test-contracts/src/test/java/com/davidparry/factory/contract/ArrivalsTest.java](../../../factory-test-contracts/src/test/java/com/davidparry/factory/contract/ArrivalsTest.java) is the first test of `Arrivals`. It exercises the behavior named by that method: what is still missing is asked for until enough has arrived. Other tests in that file: `whatArrivedBeforeTheWaitRanOutIsAllThereIs`.
