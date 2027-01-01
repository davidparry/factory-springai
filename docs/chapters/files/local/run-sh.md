# run.sh

Shell script in `ops/local`. Source: [ops/local/run.sh](../../../../ops/local/run.sh).

## The file

Starts the factory on this machine the way the cloud deployment runs it, and leaves the admin UI up so you can look at it.

```
ops/local/run.sh              Postgres, Redis, Kafka, Prometheus, the request page, Mailpit, the app, the admin UI, then the Playwright pet-adoption smoke
ops/local/run.sh --no-smoke   start the same services without submitting a workflow
ops/local/run.sh down         stop the app, the admin UI, and both local Docker stacks, keeping their data
ops/local/run.sh down -v      stop them and delete the data
```

down looks past the pid files. It stops whatever is listening on 5173 and, when that process belongs to this repo, on 8080. It then stops the Cloud Foundry containers and the containers from ops/local/compose.yaml. A new start does the same cleanup, without deleting data, first.

"Spring cloud" here is the cloudfoundry profile: the jar reads Postgres, Redis and Kafka from VCAP\_SERVICES, the same bindings a Cloud Foundry foundation injects. This repo has no Spring Cloud Config server. The local profile is on as well. This script gives that process an admin token and prints it here, and only here, so it can be pasted into the Admin token box. A cloud deploy does not print it. Once the admin UI is answering, the script prints its URL and runs live-ui.sh against it.

The smoke submits CL:smoke-client in the browser, answers workflow requests and waits for delivery. The app and UI stay up on success or failure; the launcher returns the smoke result.

## Training

1. What does `run.sh` do?
2. How do you run `run.sh`?
3. Which files name `run.sh`?

### Answers

1. Starts the factory on this machine the way the cloud deployment runs it, and leaves the admin UI up so you can look at it.
2. `ops/local/run.sh`: Postgres, Redis, Kafka, Prometheus, the request page, Mailpit, the app, the admin UI, then the Playwright pet-adoption smoke; `ops/local/run.sh --no-smoke`: start the same services without submitting a workflow; `ops/local/run.sh down`: stop the app, the admin UI, and both local Docker stacks, keeping their data; `ops/local/run.sh down -v`: stop them and delete the data.
3. [CloudFoundryProfileTest](../../../../factory-app/src/test/java/com/davidparry/factory/config/CloudFoundryProfileTest.java), [LocalChangeBranch](../../adapter/improvement/LocalChangeBranch.md), [ServiceBindings](../../../../factory-app/src/integration/java/com/davidparry/factory/e2e/ServiceBindings.java), [application-client-mcp.yml](../configuration/application-client-mcp-yml.md), [application-cloudfoundry.yml](../configuration/application-cloudfoundry-yml.md), [application-git-mcp.yml](../configuration/application-git-mcp-yml.md), [local/compose.yaml](../cloudfoundry/local-compose-yaml.md), [local/hitl.conf](../cloudfoundry/local-hitl-conf.md) and 1 more.
