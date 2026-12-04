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
3. Which project types use `StatusNotice`?

### Answers

1. The status change a `RunNotice` publishes when a run waits for answers, completes or escalates.
2. `StatusNotice(WorkId work, RunStatus status, String reason, Request request)`
3. [HumanGate](HumanGate.md), [InMemoryRunNotice](../../adapter/messages/InMemoryRunNotice.md), [NoticeCodec](../../adapter/messages/NoticeCodec.md), [RunCoordinator](RunCoordinator.md), [RunNotice](RunNotice.md), [RunPass](../../adapter/graph/RunPass.md) and [TopicRunNotice](../../adapter/messages/TopicRunNotice.md).
