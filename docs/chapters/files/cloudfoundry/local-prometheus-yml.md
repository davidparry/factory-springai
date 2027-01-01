# local/prometheus.yml

YAML file in `ops/cloudfoundry/local`. Source: [ops/cloudfoundry/local/prometheus.yml](../../../../ops/cloudfoundry/local/prometheus.yml).

## The file

Scrape config for the Prometheus that runs with the laptop's Cloud Foundry stack. It stores every sample for 15 days and scrapes the factory on the host, plus itself. The alert rules are the same file the end-to-end suite loads.

Keys:

- `global`
- `global.scrape_interval` = `5s`
- `global.evaluation_interval` = `15s`
- `rule_files`
- `scrape_configs`
- `scrape_configs[].job_name` = `factory-springai`
- `scrape_configs[].metrics_path` = `/actuator/prometheus`
- `scrape_configs[].authorization`: The laptop's Cloud Foundry profile is not local, so the scrape sends the admin token.
- `scrape_configs[].static_configs`
- `scrape_configs[].job_name` = `prometheus`
- `scrape_configs[].static_configs`

## Training

1. What is `local/prometheus.yml` for?
2. Which jobs does `local/prometheus.yml` scrape?
3. Which files name `local/prometheus.yml`?

### Answers

1. Scrape config for the Prometheus that runs with the laptop's Cloud Foundry stack.
2. `factory-springai`, `prometheus`.
3. [FactoryStackE2EIT](../suites/FactoryStackE2EIT.md), [local/compose.yaml](local-compose-yaml.md) and [rules/guardrails.yml](../prometheus/rules-guardrails-yml.md).
