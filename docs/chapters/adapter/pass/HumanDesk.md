# HumanDesk

Package `com.davidparry.factory.adapter.pass`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/pass/HumanDesk.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/pass/HumanDesk.java).

## The type

Where a person's answer meets a run: finds the request a link's token opens, records the person's decision once beside the run's `PersonRequest`, which resuming the run settles, and issues a request a new link. Opening a request never writes, because mail and chat scanners open links on their own.

Public surface:

- `HumanDesk(AgentPlatform platform, AgentProcessRepository processes, RequestTokens tokens, HumanLinks links, HumanRequests requests, HumanNotifier notifier, PassListener listener, RunLocks locks, Clock clock, String linkBase)`
- `Optional<Found> find(String token)`: The request `token` opens, as the run has it now; empty when it opens none.
- `Decided decide(String token, Submission submission)`: Records a person's decision on the request `token` opens, if it is still open.
- `List<WorkId> expire(List<AgentProcess> waiting)`: The runs among `waiting` whose open request expired before anyone decided it, for the caller to resume: resuming one settles its request as expired, which escalates it.
- `Optional<Reissued> reissue(WorkId work, String id)`: Issues the open request `id` on `work` a new link, which makes its older links stop working, and sends it to the request's inboxes again.
- `List<Overview> requests(WorkId work)`: Every request the run on `work` asked, with where it stands and how its notices went.
- `Optional<StatusNotice.Request> waiting(AgentProcess process)`: Sends the link of the request `process` has just started waiting at to the inboxes its rule names, when this node opened it.

Nested record `HumanDesk.Found`: A request as a link's token found it.

- `Found(WorkId work, HumanRequest request, HumanRequestStatus status, Optional<HumanDecision> decision)`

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

Nested record `Decided.Expired`: The request expired before the answer came.

- `Expired(Found found)`

Nested record `Decided.Closed`: The run has ended or moved on.

- `Closed(Found found)`

Nested record `Decided.Refused`: The answer names what the request does not accept, such as an outcome it does not offer.

- `Refused(Found found, String field)`

Nested record `Decided.NotFound`: The token opens no request.

- `NotFound()`

Nested record `Decided.Busy`: Another node saved the run first; the answer was not recorded.

- `Busy()`

Nested record `HumanDesk.Reissued`: The result of issuing a new link.

- `Reissued(HumanRequest request, HumanRequestStatus status, String link)`

Nested record `HumanDesk.Overview`: A request with where it stands, its decision, and how each notice about it went.

- `Overview(HumanRequest request, HumanRequestStatus status, Optional<HumanDecision> decision, List<HumanDelivery> deliveries)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Embabel platform and processes.** The AgentPlatform holds the agents and runs their processes. createAgentProcess starts one from ProcessOptions, which carry its Budget, its early-termination policies, its tool-call context, its context id and the Identities it runs for, and run carries it on the caller's thread until it reaches a goal, waits or stops. EmbabelRuns starts, resumes and restarts each pass this way, with the run's owner as its User, and binds the requirements onto the process so its event listeners hear them; AgentInvocation runs the improvement agent to its goal in one call. In `HumanDesk`: `AgentPlatform` in `platform` and the constructor; `AgentProcess` in `find`, `record`, `expire`, `reissue` and 7 more.
- **Embabel process repository.** The processes the platform knows, each with its AgentProcessStatusCode: NOT_STARTED, RUNNING, WAITING, PAUSED, COMPLETED, FAILED, TERMINATED, KILLED or STUCK. A process this instance does not hold is rebuilt from its newest snapshot. EmbabelRuns and HumanDesk save a process through it after changing its blackboard, RunStates maps each status code onto the run's status, and each snapshot store keeps a snapshot's code, so the runs that are waiting can be listed without restoring them. In `HumanDesk`: `AgentProcessRepository` in `processes` and the constructor; `AgentProcessStatusCode` in `waitingFor`.

## Training

1. What is `HumanDesk` responsible for?
2. Which methods does `HumanDesk` expose?
3. Which project types use `HumanDesk`?
4. Which Embabel pieces does `HumanDesk` use, and where?

### Answers

1. Where a person's answer meets a run: finds the request a link's token opens, records the person's decision once beside the run's `PersonRequest`, which resuming the run settles, and issues a request a new link.
2. `find`, `decide`, `expire`, `reissue`, `requests`, `waiting`.
3. [HitlConfig](../../config/HitlConfig.md), [HitlController](../../hitl/HitlController.md), [HumanRequestController](../../admin/HumanRequestController.md), [PassEvents](PassEvents.md), [RunConfig](../../config/RunConfig.md) and [WaitSweeper](WaitSweeper.md).
4. Embabel platform and processes: `AgentPlatform` in `platform` and the constructor; `AgentProcess` in `find`, `record`, `expire`, `reissue` and 7 more. Embabel process repository: `AgentProcessRepository` in `processes` and the constructor; `AgentProcessStatusCode` in `waitingFor`.
