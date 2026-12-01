# hitl/manifest.yml

YAML file in `ops/cloudfoundry/hitl`. Source: [ops/cloudfoundry/hitl/manifest.yml](../../../../ops/cloudfoundry/hitl/manifest.yml).

## The file

The page a request link opens, as an app of its own: factory-hitl-ui's build behind nginx, on the one public route. nginx forwards only the page's two calls, to the factory's internal route, and a network policy lets only this app reach it. deploy.sh pushes it after the factory, from a folder holding this directory's nginx.conf, page.conf and buildpack.yml, and the build in public/.

Keys:

- `applications`
- `applications[].name` = `factory-hitl`
- `applications[].instances` = `((instances))`
- `applications[].memory` = `64M`
- `applications[].disk_quota` = `256M`
- `applications[].buildpacks`
- `applications[].routes`
- `applications[].health-check-type` = `http`
- `applications[].health-check-http-endpoint` = `/r`
- `applications[].env`
- `applications[].metadata`

## Training

1. What is `hitl/manifest.yml` for?
2. Which keys does `hitl/manifest.yml` set?
3. Which files name `hitl/manifest.yml`?

### Answers

1. The page a request link opens, as an app of its own: factory-hitl-ui's build behind nginx, on the one public route.
2. `applications[].name`, `applications[].instances`, `applications[].memory`, `applications[].disk_quota`, `applications[].buildpacks`, `applications[].routes`, `applications[].health-check-type`, `applications[].health-check-http-endpoint`, `applications[].env`, `applications[].metadata`.
3. [BackendBootIT](../suites/BackendBootIT.md), [CloudFoundryProfileTest](../../../../factory-app/src/test/java/com/davidparry/factory/config/CloudFoundryProfileTest.java), [deploy.sh](deploy-sh.md) and [manifest.yml](manifest-yml.md).
