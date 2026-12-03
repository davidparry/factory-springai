# PassListener

Package `com.davidparry.factory.adapter.pass`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/pass/PassListener.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/pass/PassListener.java).

## The type

What a run's steps report for the factory's own meters, beside the events Embabel publishes.

Public surface:

- `String RUN = "run"`: The step tag of a guardrail that stopped a whole run rather than one step's try.
- `default void screened(String outcome, Duration took)`: The screen read a pass's texts in `took`: `allowed`, or the reason it refused.
- `default void attempted(AgentId agent, String result, String reason)`: A try of `agent` ended: `succeeded`, or the kind of failure, with its reason code; `reason` is empty for a try that succeeded.
- `default void guardrailViolated(String step, ReasonCode reason)`: A guardrail stopped a try of `step`, an agent id, or the whole run when `step` is `RUN`.
- `default void humanRequested(AgentId agent, String kind, String rule)`: A request for a person opened.
- `default void humanDecided(String kind, String outcome, Duration waited)`: A person decided a request after `waited`.
- `default void mcpCalled(String agent, String tool, String outcome)`: `agent` called MCP tool `tool`: `traced`, `failed`, or `unverified` when refused.
- `static PassListener none()`

Implemented by [FactoryMeters](../../observability/FactoryMeters.md).

## Training

1. What is `PassListener` responsible for?
2. Which methods does `PassListener` expose?
3. What does the test `theListenerWithoutMetersHearsEveryReportAndKeepsNothing` cover?

### Answers

1. What a run's steps report for the factory's own meters, beside the events Embabel publishes.
2. `screened`, `attempted`, `guardrailViolated`, `humanRequested`, `humanDecided`, `mcpCalled`, `none`.
3. `theListenerWithoutMetersHearsEveryReportAndKeepsNothing` in [factory-core/src/test/java/com/davidparry/factory/adapter/pass/PassListenerTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/pass/PassListenerTest.java) is the first test of `PassListener`. It exercises the behavior named by that method: the listener without meters hears every report and keeps nothing.
