# prometheus.yml

YAML file in `ops/prometheus`. Source: [ops/prometheus/prometheus.yml](../../../../ops/prometheus/prometheus.yml).

## The file

Scrape config used by the E2E suite and as the starting point for a deployed Prometheus. \_\_APP\_TARGET\_\_ is replaced at test time with the host and port the application bound to.

Keys:

- `global`
- `global.scrape_interval` = `1s`
- `global.evaluation_interval` = `1s`
- `rule_files`
- `scrape_configs`
- `scrape_configs[].job_name` = `factory-springai`
- `scrape_configs[].metrics_path` = `/actuator/prometheus`
- `scrape_configs[].authorization`: Outside the local profile the scrape needs a bearer token: factory.metrics.token when set, otherwise an admin token.
- `scrape_configs[].static_configs`

## Training

1. What is `prometheus.yml` for?
2. Which jobs does `prometheus.yml` scrape?
3. Which files name `prometheus.yml`?

### Answers

1. Scrape config used by the E2E suite and as the starting point for a deployed Prometheus.
2. `factory-springai`.
3. [FactoryStackE2EIT](../suites/FactoryStackE2EIT.md), [local/compose.yaml](../cloudfoundry/local-compose-yaml.md) and [rules/guardrails.yml](rules-guardrails-yml.md).
