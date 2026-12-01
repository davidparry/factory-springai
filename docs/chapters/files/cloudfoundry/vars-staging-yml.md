# vars-staging.yml

YAML file in `ops/cloudfoundry`. Source: [ops/cloudfoundry/vars-staging.yml](../../../../ops/cloudfoundry/vars-staging.yml).

## The file

Staging: one instance. A rolling deployment starts a second beside it, so the space's quota needs room for two. deploy.sh refuses to push unless cf targets this space.

Keys:

- `space` = `staging`
- `instances` = `1`
- `memory` = `2G`

## Training

1. What is `vars-staging.yml` for?
2. Which top-level keys does `vars-staging.yml` set?
3. Which file reads the values `vars-staging.yml` sets?

### Answers

1. Staging: one instance.
2. `space`, `instances`, `memory`.
3. [hitl/manifest.yml](hitl-manifest-yml.md) and [manifest.yml](manifest-yml.md) reads `((instances))`, `((space))` and `((memory))` from it.
