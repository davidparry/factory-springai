# create-services.sh

Shell script in `ops/cloudfoundry`. Source: [ops/cloudfoundry/create-services.sh](../../../../ops/cloudfoundry/create-services.sh).

## The file

Creates the six user-provided services the factory binds to, in the space cf targets, which must be the one the environment's vars file names. Postgres and Redis are yours: Cloud SQL and Memorystore on GCP, Azure Database and Azure Cache, Amazon RDS and ElastiCache, or the containers on a laptop. Run it again whenever a credential changes. A service is replaced whole when its variables are set, so set all of them, and left alone when they are not.

```
DB_HOSTNAME=10.0.0.5 DB_NAME=factory DB_USERNAME=factory DB_PASSWORD=... \
DB_SSLROOTCERT="$(cat server-ca.pem)" \
REDIS_URI=rediss://:secret@10.0.0.6:6379 REDIS_TLS_CA="$(cat redis-ca.pem)" \
KAFKA_BOOTSTRAP_SERVERS=pkc-a1b2c.eu-central-1.aws.confluent.cloud:9092 \
KAFKA_USERNAME=... KAFKA_PASSWORD=... \
LLM_ANTHROPIC_API_KEY=... LLM_OPENAI_API_KEY=... OLLAMA_URL=https://ollama.example.com \
ops/cloudfoundry/create-services.sh staging
```

The model keys are not ANTHROPIC\_API\_KEY and OPENAI\_API\_KEY, so the keys a shell holds for running the app locally never end up in a binding by accident. Kafka speaks SASL\_SSL with PLAIN unless KAFKA\_SECURITY\_PROTOCOL and KAFKA\_SASL\_MECHANISM say otherwise; for SCRAM, set KAFKA\_SASL\_JAAS\_CONFIG to the provider's whole sasl.jaas.config line instead of the username and password. Postgres defaults to port 5432 and sslmode verify-full. Set DB\_SSLMODE=disable only where the server has no TLS, as the laptop's containers do.

factory-admin holds the admin API's token and the run API's token. The script makes each the first time and never prints them; cf env factory-springai shows them to Space Developers. ADMIN\_TOKEN and RUNS\_TOKEN replace them, and replacing the service needs both, because a user-provided service is replaced whole. They are not FACTORY\_ADMIN\_TOKEN and FACTORY\_RUNS\_TOKEN, for the reason the model keys are not ANTHROPIC\_API\_KEY.

## Training

1. What does `create-services.sh` do?
2. How do you run `create-services.sh`?
3. Which files name `create-services.sh`?

### Answers

1. Creates the six user-provided services the factory binds to, in the space cf targets, which must be the one the environment's vars file names.
2. `DB_HOSTNAME=10.0.0.5 DB_NAME=factory DB_USERNAME=factory DB_PASSWORD=... DB_SSLROOTCERT="$(cat server-ca.pem)" REDIS_URI=rediss://:secret@10.0.0.6:6379 REDIS_TLS_CA="$(cat redis-ca.pem)" KAFKA_BOOTSTRAP_SERVERS=pkc-a1b2c.eu-central-1.aws.confluent.cloud:9092 KAFKA_USERNAME=... KAFKA_PASSWORD=... LLM_ANTHROPIC_API_KEY=... LLM_OPENAI_API_KEY=... OLLAMA_URL=https://ollama.example.com ops/cloudfoundry/create-services.sh staging`.
3. [CloudFoundryProfileTest](../../../../factory-app/src/test/java/com/davidparry/factory/config/CloudFoundryProfileTest.java), [application-cloudfoundry.yml](../configuration/application-cloudfoundry-yml.md), [local/compose.yaml](local-compose-yaml.md) and [manifest.yml](manifest-yml.md).
