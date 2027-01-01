# ci.yml

GitHub Actions workflow in `.github/workflows`. Source: [.github/workflows/ci.yml](../../../../.github/workflows/ci.yml).

## The file

Runs on every push to trunk and every pull request, and a newer run on the same ref cancels the one in progress. verify builds and tests every module and checks that the committed docs match the code, gitleaks scans the history for secrets, trivy scans the tree for HIGH and CRITICAL vulnerabilities that have a fix, two jobs run the Redis module's tests again on Valkey and on Redis 7.0, cloudfoundry jar starts the jar Cloud Foundry runs, and once verify passes, e2e runs the E2E suite once per stack. When those jobs pass on a push to trunk, release increments the patch version, pushes that commit and starts Pages on it, unless the commit message already starts with "Release ". If Cloud Foundry deploy is enabled, it also schedules CI and ModelJars on the new candidate SHA. ops/ci.sh runs the same jobs locally and increments when they pass. CODEOWNERS names who reviews a change to a guard, a golden case, a bench expectation or a workflow, but GitHub requires that review only when branch protection on trunk asks for code-owner review.

Keys:

- `name` = `CI`
- `on`
- `on.push`
- `on.pull_request`
- `on.workflow_dispatch`
- `concurrency`
- `concurrency.group`
- `concurrency.cancel-in-progress` = `true`
- `jobs`
- `jobs.verify`: Unit tests, the Cucumber workflow layer, ArchUnit, the coverage gate, and the adapter contract tests against the Floci emulators.
- `jobs.gitleaks`: History scan for committed secrets.
- `jobs.trivy`: HIGH and CRITICAL findings that already have a fix.
- `jobs.redis-on-valkey`: The Redis module's tests again on Valkey, the BSD-licensed fork of Redis, which verify does not run them on.
- `jobs.redis-on-redis-7`: The Redis module's tests again on Redis 7.0, the older engine managed Redis on GCP, Azure, and AWS still serves.
- `jobs.cloudfoundry-jar`: The jar ops/cloudfoundry pushes, built with the flags deploy.sh builds it with and started on its own by PackagedJarIT.
- `jobs.e2e`: The same E2E suite runs once per stack, so every backend of every component runs end to end, on Floci, its own engine's container or in the application's process.
- `jobs.admin-ui`: The admin UI's production build, which type-checks it, then Microsoft Playwright against it.
- `jobs.hitl-ui`: The page a request link opens, built the same way.
- `jobs.release`: After every test job passes on a push to trunk, increment the patch version and push it.

## Training

1. What is `ci.yml` for?
2. Which jobs does `ci.yml` run?
3. What starts `ci.yml`?

### Answers

1. Runs on every push to trunk and every pull request, and a newer run on the same ref cancels the one in progress.
2. `verify`, `gitleaks`, `trivy`, `redis-on-valkey`, `redis-on-redis-7`, `cloudfoundry-jar`, `e2e`, `admin-ui`, `hitl-ui`, `release`.
3. `push`, `pull_request`, `workflow_dispatch`.
