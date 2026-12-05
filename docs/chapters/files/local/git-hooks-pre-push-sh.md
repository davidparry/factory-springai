# git-hooks/pre-push.sh

Shell script in `ops/local/git-hooks`. Source: [ops/local/git-hooks/pre-push.sh](../../../../ops/local/git-hooks/pre-push.sh).

## The file

Runs the live admin UI before a push to trunk. CI does not install this hook.

```
cp ops/local/git-hooks/pre-push.sh .git/hooks/pre-push
```

A push of any other branch, and a delete of trunk, are left alone. The copy in .git/hooks has no extension, which is the name git looks up.

## Training

1. What does `git-hooks/pre-push.sh` do?
2. How do you run `git-hooks/pre-push.sh`?
3. Which project files does `git-hooks/pre-push.sh` use?

### Answers

1. Runs the live admin UI before a push to trunk.
2. `cp ops/local/git-hooks/pre-push.sh .git/hooks/pre-push`.
3. [live-ui.sh](live-ui-sh.md).
