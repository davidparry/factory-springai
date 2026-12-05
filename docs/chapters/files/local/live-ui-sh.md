# live-ui.sh

Shell script in `ops/local`. Source: [ops/local/live-ui.sh](../../../../ops/local/live-ui.sh).

## The file

Runs the admin UI against the live judge on this machine. CI does not run it.

```
ops/local/live-ui.sh
```

The factory must already be listening on 8080, with the judge on Ollama. The Playwright project types an incomplete requirements story, answers each qualifying question the judge asks, and passes only when a later round accepts the story. Git on this machine runs this script before every commit and before a push to trunk. A push of any other branch does not.

## Training

1. What does `live-ui.sh` do?
2. How do you run `live-ui.sh`?
3. Which files name `live-ui.sh`?

### Answers

1. Runs the admin UI against the live judge on this machine.
2. `ops/local/live-ui.sh`.
3. [git-hooks/pre-commit.sh](git-hooks-pre-commit-sh.md) and [git-hooks/pre-push.sh](git-hooks-pre-push-sh.md).
