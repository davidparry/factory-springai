# local/run.sh

Shell script in `ops/cloudfoundry/local`. Source: [ops/cloudfoundry/local/run.sh](../../../../ops/cloudfoundry/local/run.sh).

## The file

Runs the factory on this machine the way Cloud Foundry runs it: the jar with jdbc, redis and kafka, the profiles the manifest sets, and the bindings in VCAP\_SERVICES, here read from vcap-services.json and pointing at the containers compose.yaml starts. The model keys and Ollama come from ANTHROPIC\_API\_KEY, OPENAI\_API\_KEY and OLLAMA\_BASE\_URL, as in every other configuration. The cloudfoundry profile requires an admin token and a run token, so it makes each for each run and prints the admin token, unless FACTORY\_ADMIN\_TOKEN and FACTORY\_RUNS\_TOKEN name them. Prometheus scrapes /actuator/prometheus with the admin token. The catalog agent writes requirements/requirements.json in the repository the factory checks out for the session. This run does not publish a Docker image.

```
ops/cloudfoundry/local/run.sh [app arguments]   build the jar, start the containers, run the app
ops/cloudfoundry/local/run.sh down              stop the containers, keeping their data
ops/cloudfoundry/local/run.sh down -v           stop the containers and delete their data
```

It builds the jar every time, so the app is always the code checked out here; the build and the app use JAVA\_HOME's JDK, which must be 25. It builds the request page too, which compose.yaml serves on http://localhost:5174/r, when npm is installed, and points spring.mail at Mailpit, printing the inbox URL once the containers are up.

## Training

1. What does `local/run.sh` do?
2. How do you run `local/run.sh`?
3. Which files name `local/run.sh`?

### Answers

1. Runs the factory on this machine the way Cloud Foundry runs it: the jar with jdbc, redis and kafka, the profiles the manifest sets, and the bindings in VCAP\_SERVICES, here read from vcap-services.json and pointing at the containers compose.yaml starts.
2. `ops/cloudfoundry/local/run.sh [app arguments]`: build the jar, start the containers, run the app; `ops/cloudfoundry/local/run.sh down`: stop the containers, keeping their data; `ops/cloudfoundry/local/run.sh down -v`: stop the containers and delete their data.
3. [CloudFoundryProfileTest](../../../../factory-app/src/test/java/com/davidparry/factory/config/CloudFoundryProfileTest.java), [LocalChangeBranch](../../adapter/improvement/LocalChangeBranch.md), [ServiceBindings](../../../../factory-app/src/integration/java/com/davidparry/factory/e2e/ServiceBindings.java), [application-client-mcp.yml](../configuration/application-client-mcp-yml.md), [application-cloudfoundry.yml](../configuration/application-cloudfoundry-yml.md), [application-git-mcp.yml](../configuration/application-git-mcp-yml.md), [local/compose.yaml](local-compose-yaml.md), [local/hitl.conf](local-hitl-conf.md) and 1 more.
