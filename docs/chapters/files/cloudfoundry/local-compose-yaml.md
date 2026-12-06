# local/compose.yaml

YAML file in `ops/cloudfoundry/local`. Source: [ops/cloudfoundry/local/compose.yaml](../../../../ops/cloudfoundry/local/compose.yaml).

## The file

Postgres, Redis, Kafka and Prometheus for the laptop's Cloud Foundry run. Postgres, Redis and Kafka stand in for the Postgres, Redis, and Kafka create-services.sh binds on GCP, Azure, or AWS, on the ports vcap-services.json names. Prometheus is the store for every sample it scrapes; a cloud foundation does not provision one. The images are the ones the tests run on. The data lives in this project's own volumes, apart from the containers running-configurations.md starts, which use the same ports: stop those first. The request page's nginx and Mailpit, which catches every email an email inbox sends, come with them.

Keys:

- `name` = `factory-cloudfoundry`
- `services`
- `services.postgres`
- `services.redis`
- `services.kafka`
- `services.kafka.image` = `apache/kafka:4.2.0`: One KRaft node that advertises localhost:9092 over PLAINTEXT, as the image does by default.
- `services.prometheus`: Stores every scraped sample for 15 days and evaluates the factory's alert rules.
- `services.prometheus.image` = `prom/prometheus:v3.15.1`: The image the tests pin.
- `services.hitl`: The page a request link opens, on http://localhost:5174/r, the factory's link base by default: the build run.sh makes, behind the page.conf Cloud Foundry's nginx uses, forwarding the page's two calls to the app on the host's port 8080.
- `services.mailpit`: SMTP on 1025, which run.sh points spring.mail at, and every message it took on http://localhost:8025.
- `volumes`
- `volumes.postgres`
- `volumes.redis`
- `volumes.prometheus`

## Training

1. What is `local/compose.yaml` for?
2. Which services does `local/compose.yaml` start?
3. Which files name `local/compose.yaml`?

### Answers

1. Postgres, Redis, Kafka and Prometheus for the laptop's Cloud Foundry run.
2. `postgres`, `redis`, `kafka`, `prometheus`, `hitl`, `mailpit`.
3. [application-cloudfoundry.yml](../configuration/application-cloudfoundry-yml.md), [local/hitl.conf](local-hitl-conf.md), [live-stack.sh](../local/live-stack-sh.md), [local/run.sh](local-run-sh.md), [run.sh](../local/run-sh.md) and [try.sh](../local/try-sh.md).
