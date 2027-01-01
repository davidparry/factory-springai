#!/usr/bin/env bash
# Runs the pet-adoption workflow through the local admin UI. CI does not run it.
#
#   ops/local/live-ui.sh
#
# The factory must already be listening on 8080 with live models, and the client and git MCP
# integrations. With Playwright Chromium installed,
# the browser submits CL:smoke-client for SmokePet, answers clarifications and workflow gates,
# and waits up to 30 minutes for verified delivery. It prints the new session's workflow URL.
# The local Git hooks run this before every commit and before a push to trunk.
# Tokenless local stacks need no credentials. For an authenticated stack, set
# FACTORY_ADMIN_TOKEN or use the token already saved by one of the local runners.
set -euo pipefail

here=$(cd "$(dirname "$0")" && pwd)
root=$(cd "$here/../.." && pwd)
export PATH="${HOME}/.local/share/fnm/aliases/default/bin:/opt/homebrew/bin:${PATH}"

if ! curl -fsS --max-time 5 "http://127.0.0.1:8080/actuator/health/readiness" >/dev/null; then
  echo "live-ui: the factory is not ready on port 8080. Start the local stack with ops/local/live-stack.sh." >&2
  exit 1
fi

workflows="http://127.0.0.1:8080/api/admin/workflows"
can_open_workflow() {
  printf 'Authorization: Bearer %s\n' "$1" | curl -fs --max-time 5 -H @- "$workflows" >/dev/null
}

if [[ -z "${FACTORY_ADMIN_TOKEN:-}" ]] && ! curl -fs --max-time 5 "$workflows" >/dev/null; then
  for token_file in "$root/target/local-run/admin.token" "$root/target/live-stack/admin.token"; do
    [[ -s "$token_file" ]] || continue
    token=$(<"$token_file")
    if can_open_workflow "$token"; then
      export FACTORY_ADMIN_TOKEN="$token"
      break
    fi
  done
  if [[ -z "${FACTORY_ADMIN_TOKEN:-}" ]]; then
    echo "live-ui: cannot open the local workflow list. Set FACTORY_ADMIN_TOKEN for the running factory." >&2
    exit 1
  fi
elif [[ -n "${FACTORY_ADMIN_TOKEN:-}" ]] && ! can_open_workflow "$FACTORY_ADMIN_TOKEN"; then
  echo "live-ui: the running factory did not accept FACTORY_ADMIN_TOKEN." >&2
  exit 1
fi

cd "$root/factory-admin-ui"
FACTORY_LIVE=1 npx playwright test --project=live
