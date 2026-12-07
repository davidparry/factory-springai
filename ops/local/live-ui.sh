#!/usr/bin/env bash
# Runs the admin UI against the live judge on this machine. CI does not run it.
#
#   ops/local/live-ui.sh
#
# The factory must already be listening on 8080, with the judge on Ollama. The Playwright
# project types an incomplete requirements story and answers each qualifying question the judge
# asks. It passes when a later round accepts the story, or when the judge is still asking and
# the run escalates after its clarification rounds. Git on this machine runs this
# script before every commit and before a push to trunk. A push of any other branch does not.
# When FACTORY_ADMIN_TOKEN is unset and target/live-stack/admin.token exists, that file is the
# token the live stack generated. The local profile has no token, and then the UI sends none.
set -euo pipefail

here=$(cd "$(dirname "$0")" && pwd)
root=$(cd "$here/../.." && pwd)
export PATH="${HOME}/.local/share/fnm/aliases/default/bin:/opt/homebrew/bin:${PATH}"

token_file="$root/target/live-stack/admin.token"
if [[ -z "${FACTORY_ADMIN_TOKEN:-}" && -f "$token_file" ]]; then
  FACTORY_ADMIN_TOKEN=$(cat "$token_file")
  export FACTORY_ADMIN_TOKEN
fi

if ! curl -sf "http://127.0.0.1:8080/actuator/health" >/dev/null; then
  echo "live-ui: the factory is not listening on 8080." >&2
  echo "Start it with the Ollama judge, then retry:" >&2
  echo "  java -jar factory-app/target/factory-app-*.jar --spring.profiles.active=local,ollama-judge \\" >&2
  echo "    --factory.models.design.provider=ollama --factory.models.design.model=qwen3:8b-q4_K_M \\" >&2
  echo "    --factory.models.design.effort= --factory.models.design.max-tokens=1024 \\" >&2
  echo "    --factory.models.design.fallbacks[0].provider=ollama \\" >&2
  echo "    --factory.models.design.fallbacks[0].model=qwen3:8b-q4_K_M \\" >&2
  echo "    --factory.models.design.fallbacks[0].max-tokens=1024" >&2
  exit 1
fi

cd "$root/factory-admin-ui"
FACTORY_LIVE=1 npx playwright test --project=live
