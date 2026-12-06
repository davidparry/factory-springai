# compose.yaml

YAML file in `ops/local`. Source: [ops/local/compose.yaml](../../../../ops/local/compose.yaml).

## The file

Local services for trying the factory yourself. One component uses one backend, so start the services you need and select them with the profiles in the README. Postgres holds JDBC memory and the improvement replay. Redis holds short-term memory when the redis profile is on. MongoDB must be a replica set or every write is refused. Kafka carries run intake and status notices.

Keys:

- `services`
- `services.postgres`
- `services.redis`
- `services.mongodb`: A single-node replica set named rs0 that advertises localhost:27017.
- `services.kafka`: One KRaft node that advertises localhost:9092 over PLAINTEXT, as the image does by default.
- `volumes`
- `volumes.factory-postgres`
- `volumes.factory-redis`
- `volumes.factory-mongodb`

## Training

1. What is `compose.yaml` for?
2. Which services does `compose.yaml` start?
3. Which files name `compose.yaml`?

### Answers

1. Local services for trying the factory yourself.
2. `postgres`, `redis`, `mongodb`, `kafka`.
3. [application-cloudfoundry.yml](../configuration/application-cloudfoundry-yml.md), [local/hitl.conf](../cloudfoundry/local-hitl-conf.md), [live-stack.sh](live-stack-sh.md), [local/run.sh](../cloudfoundry/local-run-sh.md), [run.sh](run-sh.md) and [try.sh](try-sh.md).
