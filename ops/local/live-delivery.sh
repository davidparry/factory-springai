#!/usr/bin/env bash
# Runs the real Chuck smoke test on its fixed local-Ollama delivery profile.
set -euo pipefail

cd "$(dirname "$0")/../.."
candidate=${1:?usage: bash ops/local/live-delivery.sh FULL_CANDIDATE_SHA}
actual=$(git rev-parse HEAD)
if [[ "$candidate" != "$actual" || -n "$(git status --porcelain --untracked-files=normal)" ]]; then
  echo "Live delivery requires a clean checkout of $candidate (HEAD is $actual)." >&2
  exit 1
fi

profile=local-ollama-chuck
export OLLAMA_BASE_URL=http://127.0.0.1:11434
unset ANTHROPIC_API_KEY OPENAI_API_KEY SPEC_MCP_JAR

if [[ -n "${GITHUB_STEP_SUMMARY:-}" ]]; then
  printf 'Candidate: %s\n\nProfile: %s\n\nWorkflow attempt: %s\n\n' \
    "$candidate" "$profile" "${GITHUB_RUN_ATTEMPT:-1}" >> "$GITHUB_STEP_SUMMARY"
fi

# These executables are not dependencies of factory-app, so build them explicitly at this SHA.
# Clean clears any stale JARs and Failsafe evidence on a reused runner.
mvn -B clean install -Pe2e -Pall-modules -DskipTests -DskipITs -Dchapters.skip=true \
  -pl factory-app,factory-git-mcp,factory-client-mcp -am

# Select only the live-smoke execution, not the default Failsafe execution as well.
# Keep its configured reruns for diagnostics; the gate rejects a pass that required a rerun.
maven_status=0
mvn -B pre-integration-test failsafe:integration-test@live-smoke failsafe:verify@live-smoke \
  -Pe2e -Pall-modules -pl factory-app -DskipTests -DskipITs=false -Dchapters.skip=true \
  -Dit.test=ChuckSmokeE2EIT -Dlive.delivery.profile="$profile" || maven_status=$?

python3 - "$maven_status" <<'PY'
import os
from pathlib import Path
import sys
import xml.etree.ElementTree as ET

maven_status = int(sys.argv[1])
report = Path("factory-app/target/failsafe-reports/TEST-com.davidparry.factory.e2e.ChuckSmokeE2EIT.xml")
try:
    suite = ET.parse(report).getroot()
    cases = suite.findall("testcase")
    skipped = sum(case.find("skipped") is not None for case in cases)
    failures = sum(case.find("failure") is not None or case.find("error") is not None for case in cases)
    reruns = sum(child.tag in {"flakyFailure", "flakyError", "rerunFailure", "rerunError"}
                 for case in cases for child in case)
    passed = (suite.get("name") == "com.davidparry.factory.e2e.ChuckSmokeE2EIT"
              and len(cases) == 1 and suite.get("tests") == "1"
              and all(suite.get(key) == "0" for key in ("errors", "failures", "skipped"))
              and skipped == failures == reruns == maven_status == 0)
    result = (f"Chuck: {len(cases)} test(s), {skipped} skipped, "
              f"{failures} failed, {reruns} rerun/flake entries; Maven exit {maven_status}.")
except (OSError, ET.ParseError) as error:
    passed = False
    result = f"No usable Chuck Failsafe report (Maven exit {maven_status}): {error}"

print(result)
if summary := os.environ.get("GITHUB_STEP_SUMMARY"):
    with open(summary, "a", encoding="utf-8") as output:
        output.write(f"{result}\n\nGate: **{'passed' if passed else 'failed'}**\n")
sys.exit(0 if passed else 1)
PY
