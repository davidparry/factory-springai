# StatusNotice

Package `com.davidparry.factory.domain.run`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/run/StatusNotice.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/run/StatusNotice.java).

## The type

The status change a `RunNotice` publishes when a run waits for answers, completes or escalates. The payload is the work, the status and a reason code, never prompt text; a missing reason is empty. A run waiting for a person also names the request it stops at.

Public surface:

- `StatusNotice(WorkId work, RunStatus status, String reason, Request request)`
- `StatusNotice(WorkId work, RunStatus status, String reason)`: A notice that names no request.

Nested record `StatusNotice.Request`: The request a waiting run stops at: its id, kind, step and expiry.

- `Request(String id, String kind, String step, long expiresAtMillis, String link)`
- `String toString()`: Leaves the link out: it is a capability.

## Training

1. What is `StatusNotice` responsible for?
2. How is a `StatusNotice` constructed?
3. What does the test `aRequestPrintsWithoutItsLink` cover?

### Answers

1. The status change a `RunNotice` publishes when a run waits for answers, completes or escalates.
2. `StatusNotice(WorkId work, RunStatus status, String reason, Request request)`
3. `aRequestPrintsWithoutItsLink` in [factory-core/src/test/java/com/davidparry/factory/domain/run/StatusNoticeTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/run/StatusNoticeTest.java) is the first test of `StatusNotice`. It exercises the behavior named by that method: a request prints without its link. Other tests in that file: `theListenerWithoutAStoreHearsADecisionAndKeepsNothing`.
