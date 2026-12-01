# ci.sh

Shell script in `ops`. Source: [ops/ci.sh](../../../../ops/ci.sh).

## The file

Runs the jobs in ci.yml on this machine, one after another, then increments the patch version. A production deploy builds that version: ci.yml's release job increments the same way after the jobs pass on trunk, and deploy.yml builds the commit without incrementing again.

```
ops/ci.sh         verify, Redis on Valkey and Redis 7.0, the Cloud Foundry jar, every E2E stack, both UI suites, then the next patch version
ops/ci.sh --bump   increment the patch version only, which the release job runs after those jobs pass
```

The version moves in every module POM, the admin UI's package, the sample in adding-a-backend.md and the advisory line in factory-gaps.md, and the book is regenerated. Commit the result as Release \<version>. A push whose message starts with "Release " does not increment again.

## Training

1. What does `ci.sh` do?
2. How do you run `ci.sh`?
3. Which files name `ci.sh`?

### Answers

1. Runs the jobs in ci.yml on this machine, one after another, then increments the patch version.
2. `ops/ci.sh`: verify, Redis on Valkey and Redis 7.0, the Cloud Foundry jar, every E2E stack, both UI suites, then the next patch version; `ops/ci.sh --bump`: increment the patch version only, which the release job runs after those jobs pass.
3. [ci.yml](ci-yml.md).
