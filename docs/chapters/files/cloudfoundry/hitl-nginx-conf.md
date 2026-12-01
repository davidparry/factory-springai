# hitl/nginx.conf

nginx configuration in `ops/cloudfoundry/hitl`. Source: [ops/cloudfoundry/hitl/nginx.conf](../../../../ops/cloudfoundry/hitl/nginx.conf).

## The file

The request page on Cloud Foundry's nginx buildpack, which fills in {{port}} and {{env}} when the app starts. page.conf holds the part the laptop's nginx shares.

## Training

1. What is `hitl/nginx.conf` for?
2. Which files does `hitl/nginx.conf` include?
3. Which files name `hitl/nginx.conf`?

### Answers

1. The request page on Cloud Foundry's nginx buildpack, which fills in {{port}} and {{env}} when the app starts.
2. [hitl/page.conf](hitl-page-conf.md).
3. [deploy.sh](deploy-sh.md), [hitl/manifest.yml](hitl-manifest-yml.md) and [hitl/page.conf](hitl-page-conf.md).
