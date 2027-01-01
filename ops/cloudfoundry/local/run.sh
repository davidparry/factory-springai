#!/usr/bin/env bash
# Runs the factory on this machine the way Cloud Foundry runs it: the jar with jdbc, redis and kafka,
# the profiles the manifest sets, and the bindings in VCAP_SERVICES, here read from vcap-services.json
# and pointing at the containers compose.yaml starts. The model keys and Ollama come from
# ANTHROPIC_API_KEY, OPENAI_API_KEY and OLLAMA_BASE_URL, as in every other configuration. The
# cloudfoundry profile requires an admin token and a run token, so it makes each for each run and
# prints the admin token, unless FACTORY_ADMIN_TOKEN and FACTORY_RUNS_TOKEN name them. Prometheus
# scrapes /actuator/prometheus with the admin token. The catalog agent writes
# requirements/requirements.json in the repository the factory checks out for the session. This run
# does not publish a Docker image.
#
#   ops/cloudfoundry/local/run.sh [app arguments]   build the jar, start the containers, run the app
#   ops/cloudfoundry/local/run.sh down              stop the containers, keeping their data
#   ops/cloudfoundry/local/run.sh down -v           stop the containers and delete their data
#
# It builds the jar every time, so the app is always the code checked out here; the build and the
# app use JAVA_HOME's JDK, which must be 25. It builds the request page too, which compose.yaml serves
# on http://localhost:5174/r, when npm is installed, and points spring.mail at Mailpit, printing the
# inbox URL once the containers are up.
set -euo pipefail

here=$(cd "$(dirname "$0")" && pwd)
root=$(cd "$here/../../.." && pwd)
compose=(docker compose -f "$here/compose.yaml")

command -v docker >/dev/null || { echo "run: Docker is not installed" >&2; exit 1; }

if [[ ${1:-} == down ]]; then
  shift
  exec "${compose[@]}" down "$@"
fi

echo "Building the jar with jdbc, redis and kafka"
(cd "$root" && mvn -B -q clean package -pl factory-app -am -DskipTests -Dchapters.skip=true \
  -Dwithout-aws -Dwithout-gcp -Dwithout-modeljars -Dwith-redis -Dwith-kafka)
jar=$(echo "$root"/factory-app/target/factory-app-*.jar)

page="$root/factory-hitl-ui"
if command -v npm >/dev/null; then
  echo "Building the request page"
  (cd "$page" && { [[ -d node_modules ]] || npm ci --no-audit --no-fund; } && npm run build)
else
  echo "run: npm is not installed, so http://localhost:5174/r has no page; install Node.js 22" >&2
fi
# Made here, or Docker would make the mount point as root, and a later build could not empty it.
mkdir -p "$page/dist"

if [[ -z ${FACTORY_ADMIN_TOKEN:-} ]]; then
  FACTORY_ADMIN_TOKEN=$(openssl rand -hex 16)
  echo "Admin token for this run: ${FACTORY_ADMIN_TOKEN}"
  echo "Send it to /api/admin as the header Authorization: Bearer <token>."
fi
export FACTORY_ADMIN_TOKEN
if [[ -z ${FACTORY_RUNS_TOKEN:-} ]]; then
  FACTORY_RUNS_TOKEN=$(openssl rand -hex 16)
  echo "Run token for this run: ${FACTORY_RUNS_TOKEN}"
  echo "Send it to /api/runs as the header Authorization: Bearer <token>."
fi
export FACTORY_RUNS_TOKEN
metrics_token="${FACTORY_METRICS_TOKEN:-$FACTORY_ADMIN_TOKEN}"
printf '%s' "$metrics_token" >"$here/metrics-token"
chmod 644 "$here/metrics-token"
export FACTORY_METRICS_TOKEN_FILE="$here/metrics-token"

"${compose[@]}" up -d --wait

source "$here/services.sh"
configure_local_services "$here/vcap-services.json" "${compose[@]}"
echo "Mailpit: ${mailpit_url}"

# Cloud Foundry sets both. The app reads only the bindings; Spring Boot takes either as the sign
# that it runs on Cloud Foundry.
export VCAP_APPLICATION='{"application_name": "factory-springai", "space_name": "local"}'

export SPRING_PROFILES_ACTIVE=jdbc,redis,cloudfoundry

exec "${JAVA_HOME:+$JAVA_HOME/bin/}java" -jar "$jar" "$@"
