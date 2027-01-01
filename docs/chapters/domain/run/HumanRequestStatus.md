# HumanRequestStatus

Package `com.davidparry.factory.domain.run`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/run/HumanRequestStatus.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/run/HumanRequestStatus.java).

## The type

Where a request stands, worked out from the board each time rather than stored: answered, expired, closed because the run is final or has moved past it, or open.

Public surface:

- `OPEN`
- `ANSWERED`
- `EXPIRED`
- `CLOSED`
- `String code()`

## Training

1. What is `HumanRequestStatus` responsible for?
2. Which methods does `HumanRequestStatus` expose?
3. What does the test `eachStatusHasALowercaseCode` cover?

### Answers

1. Where a request stands, worked out from the board each time rather than stored: answered, expired, closed because the run is final or has moved past it, or open.
2. `code`.
3. `eachStatusHasALowercaseCode` in [factory-core/src/test/java/com/davidparry/factory/domain/run/HumanRequestStatusTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/run/HumanRequestStatusTest.java) is the first test of `HumanRequestStatus`. It exercises the behavior named by that method: each status has a lowercase code.
