# local/hitl.conf

nginx configuration in `ops/cloudfoundry/local`. Source: [ops/cloudfoundry/local/hitl.conf](../../../../ops/cloudfoundry/local/hitl.conf).

## The file

The request page on the laptop, as Cloud Foundry serves it: factory-hitl-ui's build on http://localhost:5174/r, the factory's link base by default, with the page's two calls forwarded to the app run.sh starts on the host's port 8080. compose.yaml mounts it as the http block's server.

## Training

1. What is `local/hitl.conf` for?
2. Which files does `local/hitl.conf` include?
3. Which files name `local/hitl.conf`?

### Answers

1. The request page on the laptop, as Cloud Foundry serves it: factory-hitl-ui's build on http://localhost:5174/r, the factory's link base by default, with the page's two calls forwarded to the app run.sh starts on the host's port 8080.
2. [hitl/page.conf](hitl-page-conf.md).
3. [local/compose.yaml](local-compose-yaml.md) and [hitl/page.conf](hitl-page-conf.md).
