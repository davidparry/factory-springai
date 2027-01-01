# live-ui.sh

Shell script in `ops/local`. Source: [ops/local/live-ui.sh](../../../../ops/local/live-ui.sh).

## The file

Runs the pet-adoption workflow through the local admin UI. CI does not run it.

```
ops/local/live-ui.sh
```

The factory must already be listening on 8080 with live models, and the client and git MCP integrations. With Playwright Chromium installed, the browser submits CL:smoke-client for SmokePet, answers clarifications and workflow gates, and waits up to 30 minutes for verified delivery. It prints the new session's workflow URL. The local Git hooks run this before every commit and before a push to trunk. Tokenless local stacks need no credentials. For an authenticated stack, set FACTORY\_ADMIN\_TOKEN or use the token already saved by one of the local runners.

## Training

1. What does `live-ui.sh` do?
2. How do you run `live-ui.sh`?
3. Which files name `live-ui.sh`?

### Answers

1. Runs the pet-adoption workflow through the local admin UI.
2. `ops/local/live-ui.sh`.
3. [live-stack.sh](live-stack-sh.md), [git-hooks/pre-commit.sh](git-hooks-pre-commit-sh.md), [git-hooks/pre-push.sh](git-hooks-pre-push-sh.md) and [run.sh](run-sh.md).
