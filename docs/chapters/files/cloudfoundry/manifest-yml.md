# manifest.yml

YAML file in `ops/cloudfoundry`. Source: [ops/cloudfoundry/manifest.yml](../../../../ops/cloudfoundry/manifest.yml).

## The file

The factory as one app on Cloud Foundry, on GCP, Azure, AWS, or a foundation you run yourself. deploy.sh pushes it with the jar, the environment's vars file and the version, as a rolling deployment, after create-services.sh has created the six user-provided services it binds. Work arrives on Kafka, so its one route is internal: hitl/manifest.yml's page calls it there for the requests a pack's rules open, and nothing outside the foundation can. Cloud Foundry's health checks call the actuator on the container's own port.

Keys:

- `applications`
- `applications[].name` = `factory-springai`
- `applications[].instances` = `((instances))`
- `applications[].memory` = `((memory))`
- `applications[].routes`
- `applications[].routes[].route` = `factory-springai-((space)).apps.internal`: Per space, as a route is the foundation's, and staging and production may share one.
- `applications[].buildpacks`
- `applications[].timeout` = `180`: Startup, Flyway's migrations included, can take longer than the default 60 seconds.
- `applications[].health-check-type` = `http`
- `applications[].health-check-http-endpoint` = `/actuator/health/liveness`
- `applications[].health-check-invocation-timeout` = `5`
- `applications[].readiness-health-check-type` = `http`
- `applications[].readiness-health-check-http-endpoint` = `/actuator/health/readiness`
- `applications[].readiness-health-check-invocation-timeout` = `5`: Readiness asks Postgres and Redis, which can take longer than the default second.
- `applications[].env`
- `applications[].env.SPRING_PROFILES_ACTIVE` = `jdbc,redis,cloudfoundry`: cloudfoundry last, so the bindings replace the connections jdbc and redis set.
- `applications[].env.JBP_CONFIG_OPEN_JDK_JRE`: Java 25 from the community buildpack, with a fifth of the instance left out of the memory calculator's sums: each checkout's spec server is a JVM of its own beside the factory, about 100 MB on its 64 MB heap, so four fit in 2 GB.
- `applications[].env.FACTORY_HITL_LINK_BASE` = `https://((hitl-route))/r`: Where a request's link sends a person: the page's public route.
- `applications[].services`
- `applications[].metadata`

## Training

1. What is `manifest.yml` for?
2. Which keys does `manifest.yml` set?
3. Which files name `manifest.yml`?

### Answers

1. The factory as one app on Cloud Foundry, on GCP, Azure, AWS, or a foundation you run yourself.
2. `applications[].name`, `applications[].instances`, `applications[].memory`, `applications[].routes`, `applications[].buildpacks`, `applications[].timeout`, `applications[].health-check-type`, `applications[].health-check-http-endpoint`, `applications[].health-check-invocation-timeout`, `applications[].readiness-health-check-type`, `applications[].readiness-health-check-http-endpoint`, `applications[].readiness-health-check-invocation-timeout`, `applications[].env`, `applications[].services`, `applications[].metadata`.
3. [BackendBootIT](../suites/BackendBootIT.md), [CloudFoundryProfileTest](../../../../factory-app/src/test/java/com/davidparry/factory/config/CloudFoundryProfileTest.java) and [deploy.sh](deploy-sh.md).
