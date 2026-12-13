#!/usr/bin/env bash
# Starts the factory on this machine the way the cloud deployment runs it, and leaves the admin
# UI up so you can look at it.
#
#   ops/local/run.sh              Postgres, Redis, Kafka, Prometheus, the request page, Mailpit, the app, the admin UI, then one requirements event
#   ops/local/run.sh --no-smoke   the same, without that event
#   ops/local/run.sh down         stop the app, the admin UI, and both local Docker stacks, keeping their data
#   ops/local/run.sh down -v      stop them and delete the data
#
# down looks past the pid files. It stops whatever is listening on 5173 and, when that process
# belongs to this repo, on 8080. It then stops the Cloud Foundry containers and the containers
# from ops/local/compose.yaml. A new start does the same cleanup, without deleting data, first.
#
# "Spring cloud" here is the cloudfoundry profile: the jar reads Postgres, Redis and Kafka from
# VCAP_SERVICES, the same bindings a Cloud Foundry foundation injects. This repo has no Spring Cloud Config server.
# The local profile is on as well. This script gives that process an admin token and prints it
# here, and only here, so it can be pasted into the Admin token box. A cloud deploy does not print it.
# Once the admin UI is answering, the script prints its URL, before the requirements event.
#
# The requirements event is one JSON record on factory-runs, the same shape as Giving it work.
# It checks that the board accepted the work. It does not wait for a model to finish.
set -euo pipefail

here=$(cd "$(dirname "$0")" && pwd)
root=$(cd "$here/../.." && pwd)
cloud="$root/ops/cloudfoundry/local"
compose=(docker compose -f "$cloud/compose.yaml")
local_compose=(docker compose -f "$root/ops/local/compose.yaml")
run_dir="$root/target/local-run"
app_url="http://127.0.0.1:8080"
ui_url="http://127.0.0.1:5173"

command -v docker >/dev/null || { echo "run: Docker is not installed" >&2; exit 1; }

stop_tree() {
  local pid=$1
  local child
  for child in $(pgrep -P "$pid" 2>/dev/null || true); do
    stop_tree "$child"
  done
  kill "$pid" 2>/dev/null || true
}

finish_stop() {
  local pid=$1
  local _
  stop_tree "$pid"
  for _ in 1 2 3 4 5; do
    kill -0 "$pid" 2>/dev/null || return 0
    sleep 0.2
  done
  kill -9 "$pid" 2>/dev/null || true
}

stop_recorded() {
  local file=$1
  [[ -f $file ]] || return 0
  local pid
  pid=$(cat "$file")
  if [[ -n $pid ]] && kill -0 "$pid" 2>/dev/null; then
    echo "Stopping pid ${pid}"
    finish_stop "$pid"
  fi
  rm -f "$file"
}

# True when this pid is the admin UI or a factory process from this checkout.
ours() {
  local pid=$1
  local cmd
  cmd=$(ps -ww -o command= -p "$pid" 2>/dev/null || true)
  # A trailing * is required: the jar path is followed by Spring arguments, and [[ ]] matches the whole command.
  [[ $cmd == *"${root}"* || $cmd == *factory-admin-ui* || $cmd == *factory-app-*.jar* || $cmd == *"npm run dev"* ]]
}

stop_port() {
  local port=$1
  local pid parent
  for pid in $(lsof -nP -t -iTCP:"${port}" -sTCP:LISTEN 2>/dev/null || true); do
    if [[ $port -eq 5173 ]] || ours "$pid"; then
      parent=$(ps -o ppid= -p "$pid" 2>/dev/null | tr -d ' ' || true)
      echo "Stopping pid ${pid} on port ${port}"
      finish_stop "$pid"
      if [[ -n ${parent:-} && $parent != 1 ]] && ours "$parent"; then
        echo "Stopping parent pid ${parent}"
        finish_stop "$parent"
      fi
    else
      echo "run: port ${port} is in use by pid ${pid}, which is not this factory. Left it running." >&2
    fi
  done
}

stop_deploy() {
  stop_recorded "$run_dir/ui.pid"
  stop_recorded "$run_dir/app.pid"
  stop_port 5173
  stop_port 8080
  echo "Stopping the Cloud Foundry containers"
  if [[ ${1:-} == -v ]]; then
    "${compose[@]}" down -v
    echo "Stopping the local deploy containers"
    "${local_compose[@]}" down -v
  else
    "${compose[@]}" down
    echo "Stopping the local deploy containers"
    "${local_compose[@]}" down
  fi
  local name
  for name in factory-postgres factory-redis factory-mongodb factory-kafka; do
    docker rm -f "$name" >/dev/null 2>&1 || true
  done
}

if [[ ${1:-} == down ]]; then
  shift
  stop_deploy "$@"
  exit 0
fi

smoke=1
if [[ ${1:-} == --no-smoke ]]; then
  smoke=0
  shift
fi
if [[ $# -gt 0 ]]; then
  echo "run: unknown argument: $1" >&2
  echo "usage: ops/local/run.sh [--no-smoke|down [-v]]" >&2
  exit 1
fi

if [[ -z ${JAVA_HOME:-} || ! -x ${JAVA_HOME}/bin/java ]]; then
  if [[ -x ${HOME}/.jenv/versions/25.0.5/bin/java ]]; then
    export JAVA_HOME="${HOME}/.jenv/versions/25.0.5"
  fi
fi
[[ -n ${JAVA_HOME:-} && -x ${JAVA_HOME}/bin/java ]] || { echo "run: set JAVA_HOME to a JDK 25" >&2; exit 1; }
if ! "${JAVA_HOME}/bin/java" -version 2>&1 | grep -q 'version "25'; then
  echo "run: JAVA_HOME is not JDK 25: ${JAVA_HOME}" >&2
  exit 1
fi
command -v npm >/dev/null || { echo "run: npm is not installed; the admin UI needs it" >&2; exit 1; }

echo "Stopping anything already deployed locally"
stop_deploy

if (echo >/dev/tcp/127.0.0.1/8080) >/dev/null 2>&1; then
  echo "run: port 8080 is still in use by a process that is not this factory." >&2
  exit 1
fi
if (echo >/dev/tcp/127.0.0.1/5173) >/dev/null 2>&1; then
  echo "run: port 5173 is still in use by a process that is not the admin UI." >&2
  exit 1
fi

echo "Building the jar with jdbc, redis and kafka"
(cd "$root" && mvn -B -q package -pl factory-app,factory-git-mcp,factory-client-mcp,factory-cli-mcp -am -DskipTests -DskipITs -Dchapters.skip=true \
  -Dwithout-aws -Dwithout-gcp -Dwithout-modeljars -Dwith-redis -Dwith-kafka)
version=$(awk '
  /<artifactId>factory-springai<\/artifactId>/ { found = 1; next }
  found && /<version>/ {
    sub(/.*<version>/, "")
    sub(/<\/version>.*/, "")
    print
    exit
  }
' "$root/pom.xml")
jar="$root/factory-app/target/factory-app-${version}.jar"
if [[ ! -f $jar ]]; then
  echo "run: the build did not produce ${jar}" >&2
  exit 1
fi

echo "Building the request page"
(cd "$root/factory-hitl-ui" && { [[ -d node_modules ]] || npm ci --no-audit --no-fund; } && npm run build)

echo "Starting Postgres, Redis, Kafka, Prometheus, the request page and Mailpit"
export FACTORY_PROMETHEUS_URL="${FACTORY_PROMETHEUS_URL:-http://127.0.0.1:9090}"
export SPRING_MAIL_HOST="${SPRING_MAIL_HOST:-localhost}"
export SPRING_MAIL_PORT="${SPRING_MAIL_PORT:-1025}"
"${compose[@]}" up -d --wait

mkdir -p "$run_dir"
export VCAP_APPLICATION='{"application_name": "factory-springai", "space_name": "local"}'
VCAP_SERVICES=$(cat "$cloud/vcap-services.json")
export VCAP_SERVICES
sandbox="${FACTORY_SANDBOX_ROOT:-/Users/davidparry/code/docker_mnt/agent-sandbox}"
mkdir -p "$sandbox"
export FACTORY_SANDBOX_ROOT="$sandbox"
export GIT_MCP_ROOT="$sandbox"
export GIT_MCP_COMMAND="${JAVA_HOME}/bin/java"
git_jar="$root/factory-git-mcp/target/factory-git-mcp-${version}.jar"
if [[ ! -f $git_jar ]]; then
  echo "run: the build did not produce ${git_jar}" >&2
  exit 1
fi
export GIT_MCP_JAR="$git_jar"
export CLIENT_MCP_COMMAND="${JAVA_HOME}/bin/java"
client_jar="$root/factory-client-mcp/target/factory-client-mcp-${version}.jar"
if [[ ! -f $client_jar ]]; then
  echo "run: the build did not produce ${client_jar}" >&2
  exit 1
fi
export CLIENT_MCP_JAR="$client_jar"
export CLI_MCP_COMMAND="${JAVA_HOME}/bin/java"
cli_jar="$root/factory-cli-mcp/target/factory-cli-mcp-${version}.jar"
if [[ ! -f $cli_jar ]]; then
  echo "run: the build did not produce ${cli_jar}" >&2
  exit 1
fi
export CLI_MCP_JAR="$cli_jar"
export SPRING_PROFILES_ACTIVE=jdbc,redis,cloudfoundry,local,git-mcp,client-mcp
export FACTORY_GOVERNANCE_OWNER=local
if [[ -z ${FACTORY_ADMIN_TOKEN:-} ]]; then
  if [[ -s $run_dir/admin.token ]]; then
    FACTORY_ADMIN_TOKEN=$(cat "$run_dir/admin.token")
  else
    FACTORY_ADMIN_TOKEN=$(openssl rand -hex 16)
    printf '%s' "$FACTORY_ADMIN_TOKEN" >"$run_dir/admin.token"
    chmod 600 "$run_dir/admin.token"
  fi
fi
export FACTORY_ADMIN_TOKEN

print_admin_token() {
  if [[ ",${SPRING_PROFILES_ACTIVE}," == *,local,* ]]; then
    echo "Admin token: ${FACTORY_ADMIN_TOKEN}"
    echo "Paste it into the Admin token box. It is local to this run and is not printed by a cloud deploy."
  fi
}

explain_startup_failure() {
  echo "run: the factory did not stay up. Log: ${run_dir}/app.log" >&2
  if grep -q "Migration checksum mismatch" "$run_dir/app.log" 2>/dev/null; then
    echo "run: Postgres was created from an older V1__memory.sql. That file has since changed, and Flyway will not rewrite a migration that already ran." >&2
    echo "run: reset the local data with: ops/local/run.sh down -v" >&2
  fi
}

echo "Starting the factory on ${app_url}"
nohup "${JAVA_HOME}/bin/java" -jar "$jar" --factory.governance.owner=local \
  >"$run_dir/app.log" 2>&1 &
echo $! >"$run_dir/app.pid"

ready=0
for _ in $(seq 1 90); do
  if ! kill -0 "$(cat "$run_dir/app.pid")" 2>/dev/null; then
    explain_startup_failure
    exit 1
  fi
  if curl -sf "${app_url}/actuator/health/readiness" >/dev/null; then
    ready=1
    break
  fi
  sleep 2
done
if [[ $ready -ne 1 ]]; then
  explain_startup_failure
  exit 1
fi

if [[ ! -d $root/factory-admin-ui/node_modules ]]; then
  echo "Installing the admin UI"
  (cd "$root/factory-admin-ui" && npm install)
fi
echo "Starting the admin UI on ${ui_url}"
(
  cd "$root/factory-admin-ui"
  nohup npm run dev -- --host 127.0.0.1 --port 5173 --strictPort \
    >"$run_dir/ui.log" 2>&1 &
  echo $! >"$run_dir/ui.pid"
)

ui_ready=0
for _ in $(seq 1 30); do
  if curl -sf "${ui_url}" >/dev/null; then
    ui_ready=1
    break
  fi
  sleep 1
done
if [[ $ui_ready -ne 1 ]]; then
  echo "run: the admin UI did not start. Last lines of ${run_dir}/ui.log:" >&2
  tail -n 40 "$run_dir/ui.log" >&2 || true
  exit 1
fi

echo "Admin: ${ui_url}"

if [[ $smoke -eq 1 ]]; then
  work="smoke-$(date +%Y%m%d%H%M%S)"
  payload=$(printf '%s\n' \
    "{\"work\":{\"value\":\"${work}\"},\"kind\":\"START\",\"text\":\"Invoices are issued in EUR and kept for 90 days.\",\"contexts\":[\"product:billing\"],\"owner\":\"local\",\"riskTier\":\"low\"}")
  kafka=$("${compose[@]}" ps -q kafka)
  echo "Sending a requirements event for ${work}"
  # The app creates factory-runs as it starts. Wait until the broker has that topic, so the
  # producer does not land on a cluster that has never heard of it.
  topic_ready=0
  for _ in $(seq 1 30); do
    if docker exec "$kafka" \
        /opt/kafka/bin/kafka-topics.sh --bootstrap-server localhost:9092 --list 2>/dev/null \
        | grep -qx factory-runs; then
      topic_ready=1
      break
    fi
    sleep 1
  done
  if [[ $topic_ready -ne 1 ]]; then
    echo "run: Kafka has no factory-runs topic. The factory did not create it. Log: ${run_dir}/app.log" >&2
    exit 1
  fi
  printf '%s\n' "$payload" | docker exec -i "$kafka" \
    /opt/kafka/bin/kafka-console-producer.sh --bootstrap-server localhost:9092 --topic factory-runs
  accepted=0
  for _ in $(seq 1 30); do
    if curl -sf "${app_url}/api/runs/${work}" >/dev/null; then
      accepted=1
      break
    fi
    sleep 2
  done
  if [[ $accepted -ne 1 ]]; then
    echo "run: the requirements event was sent, but ${work} is not on the board yet." >&2
    echo "The app and the UI are still running. Log: ${run_dir}/app.log" >&2
    print_admin_token
    exit 1
  fi
  echo "Requirements accepted: ${ui_url}/works/${work}"
  if command -v open >/dev/null; then
    open "${ui_url}/works/${work}"
  fi
else
  echo "Smoke test skipped."
  if command -v open >/dev/null; then
    open "${ui_url}"
  fi
fi

echo "Factory:  ${app_url}"
echo "Admin UI: ${ui_url}"
echo "Requests: http://127.0.0.1:5174/r, from a request's link; mail on http://127.0.0.1:8025"
print_admin_token
echo "Logs:     ${run_dir}/app.log and ${run_dir}/ui.log"
echo "Stop:     ops/local/run.sh down"
