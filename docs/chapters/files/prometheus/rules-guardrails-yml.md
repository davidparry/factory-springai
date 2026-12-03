# rules/guardrails.yml

YAML file in `ops/prometheus/rules`. Source: [ops/prometheus/rules/guardrails.yml](../../../../ops/prometheus/rules/guardrails.yml).

## The file

The alert rules Prometheus evaluates on the factory's meters and Embabel's: guardrail violations, a step that keeps exhausting its tool calls, schema retries, and model calls failing. Each fires as a warning. prometheus.yml loads this file, and guardrails.test.yml beside it is promtool's unit test of it.

Alerts:

- `GuardrailViolationsFiring`: Guardrail violations are never routine.
- `ToolLimitHitRepeatedly`: A step that runs past its tool cap or Embabel's tool loop fails its try, which is recoverable, but a sustained rate means a step's contract is wrong rather than the model having a bad turn.
- `SchemaRetriesExhausted`, summarized as `Structured output is failing schema validation repeatedly`
- `ModelCallsFailing`: Embabel counts every model call that failed, by model.

## Training

1. What is `rules/guardrails.yml` for?
2. Which alerts does `rules/guardrails.yml` define?
3. Which files name `rules/guardrails.yml`?

### Answers

1. The alert rules Prometheus evaluates on the factory's meters and Embabel's: guardrail violations, a step that keeps exhausting its tool calls, schema retries, and model calls failing.
2. `GuardrailViolationsFiring`, `ToolLimitHitRepeatedly`, `SchemaRetriesExhausted`, `ModelCallsFailing`.
3. [rules/guardrails.test.yml](rules-guardrails-test-yml.md), [local/prometheus.yml](../cloudfoundry/local-prometheus-yml.md) and [prometheus.yml](prometheus-yml.md).
