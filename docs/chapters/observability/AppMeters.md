# AppMeters

Package `com.davidparry.factory.observability`. Source: [factory-core/src/main/java/com/davidparry/factory/observability/AppMeters.java](../../../factory-core/src/main/java/com/davidparry/factory/observability/AppMeters.java).

## The type

Names of the meters this application owns, and the only tag keys they may carry.

Public surface:

- `String PREFIX = "app.ai."`: The prefix of every meter this application registers; the cardinality filter checks only meters that have it.
- `String GUARDRAIL_VIOLATION = PREFIX + "guardrail.violation"`: Rules enforced in code that fired, tagged by `guardrailTags`: `REFUSED` when one stopped a call, rejected a reply or stopped a run, `CORRECTED` when one changed a reply that was then kept, and `disabled` or `mismatch` when a model's profile disagrees with its provider.
- `String SCHEMA_RETRY = PREFIX + "schema.retry"`: Repair rounds of replies that failed their schema, by step.
- `String VERDICT = PREFIX + "verdict"`: Readiness verdicts that passed the guard and reached the board, by status.
- `String CLARIFICATION_ROUND = PREFIX + "clarification.round"`: Times a run started waiting for answers to its readiness verdict's questions.
- `String REQUIREMENTS_PENDING_EVALUATION = PREFIX + "requirements.pending.evaluation"`: Works whose runs wait for answers before their requirements are evaluated again: a gauge.
- `String MEMORY_WRITE = PREFIX + "memory.write"`: Board writes, by step and outcome: `appended`, `hidden` or `conflict`.
- `String MEMORY_EVENT = PREFIX + "memory.event"`: Board changes handed to a publisher, by backend and outcome: `sent` or `failed`.
- `String CONTEXT_TOKENS = PREFIX + "context.tokens"`: Estimated prompt tokens per call, by step, model and how the memory was chosen.
- `String STEP_ATTEMPT = PREFIX + "step.attempt"`: Attempts at a run's steps, by step and outcome: `succeeded`, or the failure's kind: `transient`, `conflict`, `semantic` or `fatal`.
- `String RUN_STATUS = PREFIX + "run.status"`: Run status changes, by the status entered.
- `String SCREEN = PREFIX + "screen"`: The time each pass spent screening the run's text, by outcome: `allowed`, or the reason the screen refused a text for.
- `String MODEL_ROUTE = PREFIX + "model.route"`: What each of an agent's models did with a call, by step, model and outcome: served, skipped-&lt;reason&gt; or failed-&lt;reason&gt;.
- `String MODEL_COST = PREFIX + "model.cost"`: US dollars spent on calls, by step and model, at the list prices in each model's profile.
- `String MODEL_TOKENS = PREFIX + "model.tokens"`: Tokens calls read and wrote, by step, model and type: `input` read fresh, `cache_read` and `cache_write` from and to the provider's prompt cache, and `output`.
- `String RUN = PREFIX + "run"`: An observation of one pass of a run, timed by the status it left the run in.
- `String STEP = PREFIX + "step"`: An observation of one step, all its attempts included, timed by step and how the step ended.
- `String MODEL_CALL = PREFIX + "model.call"`: An observation of one call on a model, repairs and tool rounds included, timed by step and model.
- `String MCP_CALL = PREFIX + "mcp.call"`: MCP tool calls, by step, tool and outcome: `traced`, `unverified` or `failed`.
- `String MCP_CALL_DURATION = PREFIX + "mcp.call.duration"`: The time MCP tool calls that reached their server took, by step, tool and outcome: `traced` or `failed`.
- `String HUMAN_REQUEST = PREFIX + "human.request"`: Requests a pack's rules opened for a person, by step, type (`review` or `failure`) and rule (`always`, `output`, `failed` or `tries`).
- `String HUMAN_DECISION = PREFIX + "human.decision"`: Decisions people recorded, by type and outcome: approve, proceed, needs-info or reject.
- `String HUMAN_NOTICE = PREFIX + "human.notice"`: Notices about requests, by type (the inbox's: slack, teams, email, webhook, status-topic or memory), outcome (`delivered` or `failed`) and error, such as `http-429`.
- `String HUMAN_WAIT = PREFIX + "human.wait"`: How long each request waited for its decision, by type and outcome.
- `String CANARY = PREFIX + "canary"`: Canary checks of readiness's models, by model and outcome: `passed`, `failed`, `error` or `skipped`.
- `String JUDGED = PREFIX + "judged"`: Outputs a judge scored, by step and outcome: `accepted` or `rejected`.
- `String UNJUDGED = PREFIX + "unjudged"`: Outputs a judge could not score, by step and the reason code.
- `String SECURITY_REVIEW = PREFIX + "security.review"`: Security reviews, by the checkpoint and whether a critical finding blocks the run.
- `String VIOLATION = PREFIX + "violation"`: Runtime checks that failed, by their class and severity.
- `Set<String> ALLOWED_TAG_KEYS`: Tag keys allowed on `PREFIX` meters.
- `String NONE = "none"`: The value of a tag that does not apply to the event, such as the step of a model-limits check or the model of an unverified MCP call.
- `String REFUSED = "refused"`: The `GUARDRAIL_VIOLATION` outcome when the rule stopped a call, rejected its reply or stopped a run.
- `String CORRECTED = "corrected"`: The `GUARDRAIL_VIOLATION` outcome when the rule changed a reply, such as a READY verdict made NEEDS_CLARIFICATION, and the changed reply was kept.
- `static Tags guardrailTags(String rule, String step, String model, String outcome)`: The tags of a `GUARDRAIL_VIOLATION` that did not fire on a tool call.
- `static Tags guardrailTags(String rule, String step, String model, String tool, String outcome)`: The tags of a `GUARDRAIL_VIOLATION`: the rule, the step, model and pack tool it fired on, and what it did.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Micrometer.** MeterRegistry, Counter, Timer, DistributionSummary, and Observation. AppMeters names the factory's own meters and the only tag keys they may carry, and the Prometheus registry publishes them. Spring AI's chat client observations go through the same ObservationRegistry under Spring AI's own names. `AppMeters.guardrailTags` uses `Tags`.

## Training

1. What is `AppMeters` responsible for?
2. Which methods does `AppMeters` expose?
3. What does the test `aGuardrailTagLeftBlankOrOutReadsNone` cover?

### Answers

1. Names of the meters this application owns, and the only tag keys they may carry.
2. `guardrailTags`.
3. `aGuardrailTagLeftBlankOrOutReadsNone` in [factory-core/src/test/java/com/davidparry/factory/observability/AppMetersTest.java](../../../factory-core/src/test/java/com/davidparry/factory/observability/AppMetersTest.java) is the first test of `AppMeters`. It exercises the behavior named by that method: a guardrail tag left blank or out reads none.
