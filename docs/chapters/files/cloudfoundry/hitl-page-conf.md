# hitl/page.conf

nginx configuration in `ops/cloudfoundry/hitl`. Source: [ops/cloudfoundry/hitl/page.conf](../../../../ops/cloudfoundry/hitl/page.conf).

## The file

The request page and the two calls it makes, in a server block, for nginx.conf on Cloud Foundry and local/hitl.conf on a laptop. Each sets the root, $factory and the hitl limit\_req zone. Every other path is a 404, the factory's admin and run APIs among them.

Locations:

- `= /r`
- `/assets/`
- `~ ^/api/hitl/request(/answer)?$`
- `/`

## Training

1. What is `hitl/page.conf` for?
2. Which paths does `hitl/page.conf` answer?
3. Which files name `hitl/page.conf`?

### Answers

1. The request page and the two calls it makes, in a server block, for nginx.conf on Cloud Foundry and local/hitl.conf on a laptop.
2. `= /r`, `/assets/`, `~ ^/api/hitl/request(/answer)?$` and `/`.
3. [local/compose.yaml](local-compose-yaml.md), [deploy.sh](deploy-sh.md), [local/hitl.conf](local-hitl-conf.md), [hitl/manifest.yml](hitl-manifest-yml.md) and [hitl/nginx.conf](hitl-nginx-conf.md).
