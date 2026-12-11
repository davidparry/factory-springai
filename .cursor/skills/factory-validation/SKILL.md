---
name: factory-validation
description: >-
  After tests finish on factory-springai, run and report every change that is
  not on the requested change or addition path, and update the generated
  chapters when a page is stale. The build fails when a test fails or coverage
  is short. Do not write a test report. Use when a change is implemented, when
  tests complete, when committing, or when coverage or E2E or Playwright or
  Cucumber is discussed.
---

# Factory validation

JDK 25 (`JAVA_HOME=$HOME/.jenv/versions/25`). Do not claim a run you did not execute. A failing test or a coverage miss fails the build. Do not write a test report.

## Change path

The change path is the files the request asked to add or edit. Everything else the diff touches is collateral, including a fix in another module that a test forced, a contract shared by several backends, and a generated chapter.

For each collateral file:

1. Run the smallest suite that compiles and executes that file (module `mvn verify -pl <module> -am`, one IT class, or `npx playwright test`).
2. Report it on its own line: file, command, tests run, failures, errors, skipped.

A full reactor verify can be the factory-wide run. It does not stand in for the collateral report.

## The cloudfoundry stack

Run the `cloudfoundry` stack locally after every change, whatever the change path. CI runs it too, on Redis 7.0, but a local run finds a failure before the push:

```bash
mvn verify -Pe2e -Pall-modules -Dstack=cloudfoundry -Dredis.server=redis-7.0 -Dchapters.skip=true -DskipTests -DskipITs=false
```

## Doc book

Do not write `docs/test-report.md` or any other record of passes and failures. `mvn verify` fails the build when a test fails or coverage is short of its floor.

When source, config, or a guide the book renders has changed, regenerate and check:

```bash
java factory-app/src/docs/Chapters.java write .
java factory-app/src/docs/Chapters.java check .
```

Commit the generated `docs/chapters` and `docs/_sidebar.md` with the change. Do not hand-edit a generated page.

## Commits

Never sign a commit as the Cursor agent. Leave the author and committer to the user's `user.name` and `user.email`, and add no trailer that names Cursor: no `Co-authored-by: Cursor <cursoragent@cursor.com>`, no Cursor `Signed-off-by`. This covers `git commit-tree` and every amend, rebase, squash, and cherry-pick; take the trailer out of a message you carry over.

After each commit, check it before you push, and amend it if Cursor shows up:

```bash
git log -1 --format='%an <%ae> / %cn <%ce>%n%(trailers)'
```

If the trailer comes back after the amend, Cursor's Commit Attribution setting is adding it. Stop and ask the user to turn that setting off.

## Factory-wide commands

```bash
mvn verify -Pall-modules -Dchapters.mode=check
mvn verify -Pe2e -Pall-modules -Dstack=<id> -Dredis.server=redis -Dchapters.skip=true -DskipTests -DskipITs=false
# obsidian: -Dredis.server=valkey    cloudfoundry: -Dredis.server=redis-7.0
cd factory-admin-ui && npx playwright test
ops/local/live-ui.sh
```

`ops/local/live-ui.sh` is the local admin UI against the live judge. CI does not run it. Run it before a commit, with the factory already listening on 8080. The git hooks in `ops/local/git-hooks` run it before every commit and before a push to trunk. Install them with `cp ops/local/git-hooks/pre-commit.sh .git/hooks/pre-commit` and `cp ops/local/git-hooks/pre-push.sh .git/hooks/pre-push`.

`-DskipTests` skips Surefire only in this repo. `-DskipITs=false` keeps Failsafe. Do not run two Testcontainers Maven builds at once.
