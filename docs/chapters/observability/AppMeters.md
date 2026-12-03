# AppMeters

Package `com.davidparry.factory.observability`. Source: [factory-core/src/main/java/com/davidparry/factory/observability/AppMeters.java](../../../factory-core/src/main/java/com/davidparry/factory/observability/AppMeters.java).

## The type

Names of the meters this application owns, and the only tag keys they may carry.

Public surface:

- `String PREFIX = "app.ai."`: The prefix of every meter this application registers; the cardinality filter checks only meters that have it.
- `String GUARDRAIL_VIOLATION = PREFIX + "guardrail.violation"`: Rules enforced in code that fired, tagged by `guardrailTags`: `REFUSED` when one stopped a call, rejected a reply or stopped a run.
- `String SCHEMA_RETRY = PREFIX + "schema.retry"`: Repair rounds of replies that failed their schema, by step.
- `String MEMORY_WRITE = PREFIX + "memory.write"`: Objects added to a run's blackboard, by the step whose try added them, or `run`, and outcome `appended`.
- `String MEMORY_EVENT = PREFIX + "memory.event"`: Blackboard additions handed to a publisher, by backend and outcome: `sent` or `failed`.
- `String STEP_ATTEMPT = PREFIX + "step.attempt"`: Attempts at a run's steps, by step and outcome: `succeeded`, or the failure's kind: `transient`, `conflict`, `semantic` or `fatal`.
- `String RUN_STATUS = PREFIX + "run.status"`: Run status changes, by the status entered.
- `String SCREEN = PREFIX + "screen"`: The time each pass spent screening the run's text, by outcome: `allowed`, or the reason the screen refused a text for.
- `String MCP_CALL = PREFIX + "mcp.call"`: MCP tool calls, by step, tool and outcome: `traced`, `unverified` or `failed`.
- `String HUMAN_REQUEST = PREFIX + "human.request"`: Requests a pack's rules opened for a person, by step, type (`review` or `failure`) and rule (`always`, `output`, `failed` or `tries`).
- `String HUMAN_DECISION = PREFIX + "human.decision"`: Decisions people recorded, by type and outcome: approve, proceed, needs-info or reject.
- `String HUMAN_NOTICE = PREFIX + "human.notice"`: Notices about requests, by type (the inbox's: slack, teams, email, webhook, status-topic or memory), outcome (`delivered` or `failed`) and error, such as `http-429`.
- `String HUMAN_WAIT = PREFIX + "human.wait"`: How long each request waited for its decision, by type and outcome.
- `Set<String> ALLOWED_TAG_KEYS`: Tag keys allowed on `PREFIX` meters.
- `String NONE = "none"`: The value of a tag that does not apply to the event, such as the model of a guardrail that fired on a step rather than on one model's call.
- `String REFUSED = "refused"`: The `GUARDRAIL_VIOLATION` outcome when the rule stopped a call, rejected its reply or stopped a run.
- `static Tags guardrailTags(String rule, String step, String model, String outcome)`: The tags of a `GUARDRAIL_VIOLATION`: the rule, the step and model it fired on, and what it did.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Micrometer.** MeterRegistry, Counter, Timer, MeterFilter, and ObservationRegistry. AppMeters names the factory's own meters and the only tag keys they may carry, MetricTagGuard keeps unbounded tags off them, and the Prometheus registry publishes them beside Embabel's embabel.* meters. The model services are built with the application's ObservationRegistry, so each chat call is also timed under Spring AI's own name. `AppMeters.guardrailTags` uses `Tags`.

## Training

1. What is `AppMeters` responsible for?
2. Which methods does `AppMeters` expose?
3. Which project types use `AppMeters`?

### Answers

1. Names of the meters this application owns, and the only tag keys they may carry.
2. `guardrailTags`.
3. [AdminController](../admin/AdminController.md), [BoardEventPublisher](../adapter/events/BoardEventPublisher.md), [BoardEventsContract](../contract/BoardEventsContract.md), [FactoryMeters](FactoryMeters.md), [MeteredNoticeListener](MeteredNoticeListener.md) and [MetricTagGuard](MetricTagGuard.md).
