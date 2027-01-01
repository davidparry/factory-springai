# HumanDesk

Package `com.davidparry.factory.domain.run`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/run/HumanDesk.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/run/HumanDesk.java).

## The type

Where a person's answer meets the board: finds the request a link's token opens, records the person's decision once, and issues a request new links. Opening a request never writes, because mail and chat scanners open links on their own.

Public surface:

- `HumanDesk(MemoryStore memory, MemoryCodec codec, RequestTokens tokens, HumanNotifier notifier, RunObserver observer, Clock clock, String linkBase)`
- `Optional<Found> find(String token)`: The request `token` opens, as the board has it now; empty when it opens none.
- `Decided decide(String token, Submission submission)`: Records a person's decision on the request `token` opens, if it is still open, as by the link's holder.
- `Decided answer(WorkId work, String requestId, Submission submission, String person)`: Records the same decision as `decide`, for the request `requestId` on `work`, as by `person`.
- `Optional<Reissued> reissue(WorkId work, String id, String person)`: Issues the open request `id` on `work` new links, which makes its older links stop working: one sent again to each of the request's inboxes, and one shown to `person`, which a decision through records as theirs.
- `List<Overview> requests(WorkId work)`: Every request the run on `work` asked, with where it stands and how its notices went.

Nested record `HumanDesk.Found`: A request as a link's token found it.

- `Found(WorkId work, HumanRequest request, HumanRequestStatus status, Optional<HumanDecision> decision, long head, String holder)`

Nested record `HumanDesk.Submission`: A person's answer, checked against the request's schema.

- `Submission(String idempotencyKey, String fingerprint, String outcome, String note, String answer)`

Nested interface `HumanDesk.Decided`: What became of an answer.

Nested record `Decided.Recorded`: The decision was recorded.

- `Recorded(Found found, HumanDecision decision)`

Nested record `Decided.Replayed`: The same answer was sent again with the same key; this is the decision it recorded.

- `Replayed(Found found, HumanDecision decision)`

Nested record `Decided.Answered`: Someone else answered first.

- `Answered(Found found)`

Nested record `Decided.KeyReused`: The key was used before, for a different answer.

- `KeyReused(Found found)`

Nested record `Decided.Expired`:

- `Expired(Found found)`

Nested record `Decided.Closed`: The run is final or has moved on.

- `Closed(Found found)`

Nested record `Decided.Refused`: The answer names what the request does not accept, such as an outcome it does not offer.

- `Refused(Found found, String field)`

Nested record `Decided.NotFound`: The token opens no request.

- `NotFound()`

Nested record `Decided.Busy`: The board kept moving while the answer was recorded; another submission is still in flight.

- `Busy()`

Nested record `HumanDesk.Reissued`: The result of issuing new links.

- `Reissued(HumanRequest request, HumanRequestStatus status, String link)`

Nested record `HumanDesk.Overview`: A request with where it stands, its decision, and how each notice about it went.

- `Overview(HumanRequest request, HumanRequestStatus status, Optional<HumanDecision> decision, List<HumanDelivery> deliveries)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **SLF4J.** The logging API. Adapters log. The domain does not. HumanDesk uses `Logger` in this file.

## Training

1. What is `HumanDesk` responsible for?
2. Which methods does `HumanDesk` expose?
3. Which project types use `HumanDesk`?

### Answers

1. Where a person's answer meets the board: finds the request a link's token opens, records the person's decision once, and issues a request new links.
2. `find`, `decide`, `answer`, `reissue`, `requests`.
3. [ApprovalResumeCoordinator](../../adapter/human/ApprovalResumeCoordinator.md), [HitlConfig](../../config/HitlConfig.md), [HitlController](../../hitl/HitlController.md) and [HumanRequestController](../../admin/HumanRequestController.md).
