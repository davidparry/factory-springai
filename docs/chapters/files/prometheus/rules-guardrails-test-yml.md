# rules/guardrails.test.yml

YAML file in `ops/prometheus/rules`. Source: [ops/prometheus/rules/guardrails.test.yml](../../../../ops/prometheus/rules/guardrails.test.yml).

## The file

promtool's unit tests for guardrails.yml. The E2E suite runs them inside its Prometheus container, and by hand they run with:

```
promtool test rules guardrails.test.yml
```

Each alert has a series that fires it and one that stays under its threshold or its duration.

Keys:

- `rule_files`
- `evaluation_interval` = `1m`
- `tests`
- `tests[].interval` = `1m`: A rising violation counter fires for its rule and step once it has risen for a minute.
- `tests[].input_series`
- `tests[].alert_rule_test`
- `tests[].interval` = `1m`: More than one tool-cap refusal every ten seconds, for five minutes, per step and tool.
- `tests[].input_series`
- `tests[].alert_rule_test`
- `tests[].interval` = `1m`: An unverified call fires for its step and tool once refusals have gone on for a minute.
- `tests[].input_series`
- `tests[].alert_rule_test`
- `tests[].interval` = `1m`: Half of the clones fail, so the alert fires once that has held for five minutes.
- `tests[].input_series`
- `tests[].alert_rule_test`
- `tests[].interval` = `1m`: More than one schema retry every ten seconds summed across steps, for five minutes: two steps at four a minute fire together, and one alone does not.
- `tests[].input_series`
- `tests[].alert_rule_test`
- `tests[].interval` = `1m`
- `tests[].input_series`
- `tests[].alert_rule_test`
- `tests[].interval` = `1m`: The backlog empties at 10m and fills again at 11m: the alert fires 30 minutes after that, not before.
- `tests[].input_series`
- `tests[].alert_rule_test`
- `tests[].interval` = `1m`
- `tests[].input_series`
- `tests[].alert_rule_test`
- `tests[].interval` = `1m`: A judge that fails closed fires once the counter has risen for a minute.
- `tests[].input_series`
- `tests[].alert_rule_test`
- `tests[].interval` = `1m`: A blocked security checkpoint fires; a clear one does not.
- `tests[].input_series`
- `tests[].alert_rule_test`
- `tests[].interval` = `1m`: More than one high-severity violation every ten seconds, sustained, fires.
- `tests[].input_series`
- `tests[].alert_rule_test`

## Training

1. What is `rules/guardrails.test.yml` for?
2. Which alerts do the tests in `rules/guardrails.test.yml` expect?
3. Which files name `rules/guardrails.test.yml`?

### Answers

1. promtool's unit tests for guardrails.yml.
2. `GuardrailViolationsFiring`, `ToolLimitHitRepeatedly`, `McpCallsUnverified`, `McpCallsFailing`, `SchemaRetriesExhausted`, `RequirementsBacklogStuck`, `JudgeUnavailable`, `SecurityReviewBlocked`, `RuntimeViolationHigh`.
3. [FactoryStackE2EIT](../suites/FactoryStackE2EIT.md), [rules/guardrails.yml](rules-guardrails-yml.md) and [prometheus.yml](prometheus-yml.md).
