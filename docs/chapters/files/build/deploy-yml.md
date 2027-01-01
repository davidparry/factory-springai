# deploy.yml

GitHub Actions workflow in `.github/workflows`. Source: [.github/workflows/deploy.yml](../../../../.github/workflows/deploy.yml).

## The file

Every commit CI passes on trunk goes to staging. A release tag vX.Y.Z goes to staging, then to production once a reviewer of the production environment approves it, then becomes a GitHub Release with the jar. CI's release job increments the patch version after the tests pass and pushes that commit; this workflow builds the commit it is given and does not increment again. A production tag has to name that POM version and have same-SHA ModelJars and live Chuck evidence. Run it by hand to redeploy a ref to staging, or a release tag to production. Each environment, staging and production, holds the variables CF\_API, CF\_ORG, CF\_SPACE and CF\_ORIGIN, and the secrets CF\_USERNAME and CF\_PASSWORD of the technical user that deploys. Nothing runs until the repository variable CF\_DEPLOY is true, so until then every run shows as skipped.

Keys:

- `name` = `Deploy`
- `on`
- `on.workflow_run`
- `on.push`
- `on.workflow_dispatch`
- `permissions`
- `permissions.contents` = `read`
- `permissions.actions` = `read`
- `env`
- `env.SHA` = `${{ github.event.workflow_run.head_sha || github.sha }}`: The commit CI passed when CI started this run, else the tag or the chosen ref.
- `jobs`
- `jobs.build`: Builds the jar both environments run, with the modules the cloudfoundry profile uses.
- `jobs.build.if`: Pull requests run CI too, a fork's from a branch that may also be called trunk; only pushes to this repository deploy.
- `jobs.staging`: A rolling deployment: Cloud Foundry replaces one instance at a time, each once its health checks pass.
- `jobs.production`
- `jobs.production.if`: A hand-run deployment to production skips staging, which would otherwise skip this job too.
- `jobs.release`

## Training

1. What is `deploy.yml` for?
2. Which jobs does `deploy.yml` run?
3. What starts `deploy.yml`?

### Answers

1. Every commit CI passes on trunk goes to staging.
2. `build`, `staging`, `production`, `release`.
3. `workflow_run`, `push`, `workflow_dispatch`.
