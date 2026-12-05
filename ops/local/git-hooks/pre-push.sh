#!/usr/bin/env bash
# Runs the live admin UI before a push to trunk. CI does not install this hook.
#
#   cp ops/local/git-hooks/pre-push.sh .git/hooks/pre-push
#
# A push of any other branch, and a delete of trunk, are left alone. The copy in .git/hooks
# has no extension, which is the name git looks up.
root=$(git rev-parse --show-toplevel)
trunk=0
while read -r _local_ref local_sha remote_ref _remote_sha; do
  if [ "$remote_ref" = "refs/heads/trunk" ] && [ "$local_sha" != "0000000000000000000000000000000000000000" ]; then
    trunk=1
  fi
done
if [ "$trunk" = 1 ]; then
  exec "$root/ops/local/live-ui.sh"
fi
