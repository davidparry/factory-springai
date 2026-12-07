# live-ui.sh

Shell script in `ops/local`. Source: [ops/local/live-ui.sh](../../../../ops/local/live-ui.sh).

## The file

Runs the admin UI against the live judge on this machine. CI does not run it.

```
ops/local/live-ui.sh
```

The factory must already be listening on 8080, with the judge on Ollama. The Playwright project types an incomplete requirements story and answers each qualifying question the judge asks. It passes when a later round accepts the story, or when the judge is still asking and the run escalates after its clarification rounds. Git on this machine runs this script before every commit and before a push to trunk. A push of any other branch does not. When FACTORY\_ADMIN\_TOKEN is unset and target/live-stack/admin.token exists, that file is the token the live stack generated. The local profile has no token, and then the UI sends none.

## Training

1. What does `live-ui.sh` do?
2. How do you run `live-ui.sh`?
3. Which files name `live-ui.sh`?

### Answers

1. Runs the admin UI against the live judge on this machine.
2. `ops/local/live-ui.sh`.
3. [live-stack.sh](live-stack-sh.md), [git-hooks/pre-commit.sh](git-hooks-pre-commit-sh.md) and [git-hooks/pre-push.sh](git-hooks-pre-push-sh.md).
