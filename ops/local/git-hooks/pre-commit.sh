#!/usr/bin/env bash
# Runs the live admin UI before a commit is created. CI does not install this hook.
#
#   cp ops/local/git-hooks/pre-commit.sh .git/hooks/pre-commit
#
# The copy in .git/hooks has no extension, which is the name git looks up. It runs
# ops/local/live-ui.sh, so the factory must already be listening on 8080.
root=$(git rev-parse --show-toplevel)
exec "$root/ops/local/live-ui.sh"
