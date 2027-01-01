# CheckoutPassBarrier

Package `com.davidparry.factory.adapter.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/agent/CheckoutPassBarrier.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/agent/CheckoutPassBarrier.java).

## The type

Serializes a checkout operation with publication of the next pass's owner. Processes sharing checkout files must also share this sandbox directory and its filesystem locking semantics. The lock files are stable; never remove one to release its lock. The OS releases locks on exit.

Public surface:

- `static <T> T within(Path sandbox, WorkId work, Supplier<T> action)`

## Training

1. What is `CheckoutPassBarrier` responsible for?
2. Which methods does `CheckoutPassBarrier` expose?
3. What does the test `theSameThreadCanNestACheckoutLockForTheSameWork` cover?

### Answers

1. Serializes a checkout operation with publication of the next pass's owner.
2. `within`.
3. `theSameThreadCanNestACheckoutLockForTheSameWork` in [factory-core/src/test/java/com/davidparry/factory/adapter/agent/CheckoutPassBarrierTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/agent/CheckoutPassBarrierTest.java) is the first test of `CheckoutPassBarrier`. It exercises the behavior named by that method: the same thread can nest a checkout lock for the same work. Other tests in that file: `anInterruptedCheckoutContenderSkipsItsActionAndKeepsItsInterrupt`, `anUnopenableLockFileSkipsTheActionAndCanBeRetried`.
