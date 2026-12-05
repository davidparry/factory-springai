# git-hooks/pre-commit.sh

Shell script in `ops/local/git-hooks`. Source: [ops/local/git-hooks/pre-commit.sh](../../../../ops/local/git-hooks/pre-commit.sh).

## The file

Runs the live admin UI before a commit is created. CI does not install this hook.

```
cp ops/local/git-hooks/pre-commit.sh .git/hooks/pre-commit
```

The copy in .git/hooks has no extension, which is the name git looks up. It runs ops/local/live-ui.sh, so the factory must already be listening on 8080.

## Training

1. What does `git-hooks/pre-commit.sh` do?
2. How do you run `git-hooks/pre-commit.sh`?
3. Which project files does `git-hooks/pre-commit.sh` use?

### Answers

1. Runs the live admin UI before a commit is created.
2. `cp ops/local/git-hooks/pre-commit.sh .git/hooks/pre-commit`.
3. [live-ui.sh](live-ui-sh.md).
