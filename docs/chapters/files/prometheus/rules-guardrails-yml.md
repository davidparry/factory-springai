# rules/guardrails.yml

YAML file in `ops/prometheus/rules`. Source: [ops/prometheus/rules/guardrails.yml](../../../../ops/prometheus/rules/guardrails.yml).

## The file

The alert rules Prometheus evaluates on the factory's meters: guardrail violations, a tool cap hit again and again, MCP calls refused or failing, schema retries, and requirements left pending. Each fires as a warning. prometheus.yml loads this file, and guardrails.test.yml beside it is promtool's unit test of it.

Alerts:

- `GuardrailViolationsFiring`: Guardrail violations are never routine.
- `ToolLimitHitRepeatedly`: A pack's tool cap returning an error response is recoverable, but a sustained rate means a step's contract is wrong rather than the model having a bad turn.
- `McpCallsUnverified`: An MCP call whose \_meta did not carry the agent running the step was refused before it reached the server.
- `McpCallsFailing`: More than a fifth of the calls that reached an MCP server failed, for five minutes.
- `SchemaRetriesExhausted`, summarized as `Structured output is failing schema validation repeatedly`
- `RequirementsBacklogStuck`, summarized as `Requirements have been pending evaluation for 30 minutes`
- `JudgeUnavailable`: A judge that cannot score fails the step closed.
- `SecurityReviewBlocked`: An open critical finding holds the run.
- `RuntimeViolationHigh`: A high-severity runtime check that keeps firing means a step is leaving its contract.

## Training

1. What is `rules/guardrails.yml` for?
2. Which alerts does `rules/guardrails.yml` define?
3. Which files name `rules/guardrails.yml`?

### Answers

1. The alert rules Prometheus evaluates on the factory's meters: guardrail violations, a tool cap hit again and again, MCP calls refused or failing, schema retries, and requirements left pending.
2. `GuardrailViolationsFiring`, `ToolLimitHitRepeatedly`, `McpCallsUnverified`, `McpCallsFailing`, `SchemaRetriesExhausted`, `RequirementsBacklogStuck`, `JudgeUnavailable`, `SecurityReviewBlocked`, `RuntimeViolationHigh`.
3. [rules/guardrails.test.yml](rules-guardrails-test-yml.md), [local/prometheus.yml](../cloudfoundry/local-prometheus-yml.md) and [prometheus.yml](prometheus-yml.md).
