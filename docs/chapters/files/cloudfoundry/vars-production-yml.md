# vars-production.yml

YAML file in `ops/cloudfoundry`. Source: [ops/cloudfoundry/vars-production.yml](../../../../ops/cloudfoundry/vars-production.yml).

## The file

Production: two instances, so one keeps taking work while the other restarts. A rolling deployment starts a third beside them, so the space's quota needs room for three. deploy.sh refuses to push unless cf targets this space.

Keys:

- `space` = `production`
- `instances` = `2`
- `memory` = `2G`

## Training

1. What is `vars-production.yml` for?
2. Which top-level keys does `vars-production.yml` set?
3. Which file reads the values `vars-production.yml` sets?

### Answers

1. Production: two instances, so one keeps taking work while the other restarts.
2. `space`, `instances`, `memory`.
3. [hitl/manifest.yml](hitl-manifest-yml.md) and [manifest.yml](manifest-yml.md) reads `((instances))`, `((space))` and `((memory))` from it.
