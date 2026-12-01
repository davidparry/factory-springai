# deploy.sh

Shell script in `ops/cloudfoundry`. Source: [ops/cloudfoundry/deploy.sh](../../../../ops/cloudfoundry/deploy.sh).

## The file

Pushes the factory to the space cf targets, which must be the one the environment's vars file names, as a rolling deployment: Cloud Foundry starts each new instance, waits for its health checks, then stops an old one, so work keeps flowing. Without a jar it builds one with the modules the profile uses: jdbc, redis and kafka. The version label is the jar's own build.version.

Then it pushes the page a request's link opens, hitl/manifest.yml, from factory-hitl-ui's build, which it makes with npm when none is given, and lets only that app reach the factory's port. The page's route is the vars file's hitl-route, or factory-hitl-\<space> on the org's default domain.

```
ops/cloudfoundry/deploy.sh staging|production [path/to/factory-app.jar] [path/to/factory-hitl-ui/dist]
```

STRATEGY=canary starts one new instance and pauses there, until cf continue-deployment factory-springai replaces the rest. cf cancel-deployment factory-springai stops a deployment of either kind and goes back to the instances that were running. cf rollback factory-springai --version N goes back to an earlier revision; cf revisions factory-springai lists them.

## Training

1. What does `deploy.sh` do?
2. How do you run `deploy.sh`?
3. Which files name `deploy.sh`?

### Answers

1. Pushes the factory to the space cf targets, which must be the one the environment's vars file names, as a rolling deployment: Cloud Foundry starts each new instance, waits for its health checks, then stops an old one, so work keeps flowing.
2. `ops/cloudfoundry/deploy.sh staging|production [path/to/factory-app.jar] [path/to/factory-hitl-ui/dist]`.
3. [ci.yml](../build/ci-yml.md), [deploy.yml](../build/deploy-yml.md), [hitl/manifest.yml](hitl-manifest-yml.md), [manifest.yml](manifest-yml.md), [vars-production.yml](vars-production-yml.md) and [vars-staging.yml](vars-staging-yml.md).
