# local/vcap-services.json

JSON file in `ops/cloudfoundry/local`. Source: [ops/cloudfoundry/local/vcap-services.json](../../../../ops/cloudfoundry/local/vcap-services.json).

## The file

The service bindings run.sh hands the app as VCAP\_SERVICES, in the shape Cloud Foundry gives a bound app: factory-db, factory-redis and factory-kafka, pointing at the Postgres, Redis and Kafka containers compose.yaml starts. The model keys and Ollama are not bound here; run.sh leaves them to the shell's environment.

Bindings:

- `factory-db`, a `user-provided` service
- `factory-redis`, a `user-provided` service
- `factory-kafka`, a `user-provided` service

## Training

1. What is `local/vcap-services.json` for?
2. Which services does `local/vcap-services.json` bind?
3. Which files name `local/vcap-services.json`?

### Answers

1. The service bindings run.sh hands the app as VCAP\_SERVICES, in the shape Cloud Foundry gives a bound app: factory-db, factory-redis and factory-kafka, pointing at the Postgres, Redis and Kafka containers compose.yaml starts.
2. `factory-db`, `factory-redis`, `factory-kafka`.
3. [CloudFoundryProfileTest](../../../../factory-app/src/test/java/com/davidparry/factory/config/CloudFoundryProfileTest.java), [ServiceBindings](../../../../factory-app/src/integration/java/com/davidparry/factory/e2e/ServiceBindings.java), [local/compose.yaml](local-compose-yaml.md), [local/run.sh](local-run-sh.md) and [run.sh](../local/run-sh.md).
