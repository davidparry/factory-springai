# SeenDeliveries

Package `com.davidparry.factory.domain.run`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/run/SeenDeliveries.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/run/SeenDeliveries.java).

## The type

The deliveries the intake has taken, so one that arrives again is not queued twice. Each delivery has an index work of its own, `intake-seen-<sha256 of its key>`, holding a marker that names the work the delivery was for. A claim appends the marker at the head it read, the empty head 0 for a delivery never seen, so of two copies that arrive together one claims it and the other finds it claimed. A delivery that could not be queued is released, which hides its marker, so the next copy is taken. They are ordinary board works, so every board backend keeps them and instances that share a store share them. Run intake refuses work ids with this prefix.

Public surface:

- `String PREFIX = "intake-seen-"`: The prefix of every delivery's index work, which no run's work may start with.
- `MemoryId SEEN = new MemoryId("intake-seen")`: The slice an index work keeps its marker in.
- `SeenDeliveries(MemoryStore memory)`
- `static WorkId work(String key)`: The index work of the delivery with `key`.
- `static boolean reserved(WorkId work)`: Whether `work` is a delivery's index work rather than a run's.
- `boolean claim(String key, WorkId target)`: Marks the delivery with `key` taken, for `target`.
- `void release(String key)`: Lets the delivery with `key` be taken again, once it could not be queued.

## Training

1. What is `SeenDeliveries` responsible for?
2. Which methods does `SeenDeliveries` expose?
3. What does the test `aDeliveryIsClaimedOnceAndItsMarkerNamesItsWork` cover?

### Answers

1. The deliveries the intake has taken, so one that arrives again is not queued twice.
2. `work`, `reserved`, `claim`, `release`.
3. `aDeliveryIsClaimedOnceAndItsMarkerNamesItsWork` in [factory-core/src/test/java/com/davidparry/factory/domain/run/SeenDeliveriesTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/run/SeenDeliveriesTest.java) is the first test of `SeenDeliveries`. It exercises the behavior named by that method: a delivery is claimed once and its marker names its work. Other tests in that file: `aReleasedDeliveryIsTakenAgain`, `ofTwoCopiesThatArriveTogetherOnlyOneIsClaimed`, `aReleaseThatMeetsAMovedIndexHidesTheMarkerOnItsNextTry`, `aClaimOnAnIndexThatKeepsMovingIsGivenUpOn`, `aReleaseOnAnIndexThatKeepsMovingIsGivenUpOn`, `eachKeyHasAReservedIndexWorkNamedByItsSha256`, `aDigestThisJvmLacksIsAnIllegalState`.
