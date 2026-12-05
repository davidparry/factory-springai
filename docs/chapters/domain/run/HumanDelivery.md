# HumanDelivery

Package `com.davidparry.factory.domain.run`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/run/HumanDelivery.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/run/HumanDelivery.java).

## The type

How one notice reached, or failed to reach, one inbox, appended to the link's index work rather than the run's board so a slow send never moves the board under a running pass. It names the inbox, never its address.

Public surface:

- `HumanDelivery(String inbox, String type, String event, String outcome, int attempts, String error, long atMillis)`

## Training

1. What is `HumanDelivery` responsible for?
2. How is a `HumanDelivery` constructed?
3. What does the test `aDeliveryWithoutAnErrorHasAnEmptyOne` cover?

### Answers

1. How one notice reached, or failed to reach, one inbox, appended to the link's index work rather than the run's board so a slow send never moves the board under a running pass.
2. `HumanDelivery(String inbox, String type, String event, String outcome, int attempts, String error, long atMillis)`
3. `aDeliveryWithoutAnErrorHasAnEmptyOne` in [factory-core/src/test/java/com/davidparry/factory/domain/run/HumanDeliveryTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/run/HumanDeliveryTest.java) is the first test of `HumanDelivery`. It exercises the behavior named by that method: a delivery without an error has an empty one.
