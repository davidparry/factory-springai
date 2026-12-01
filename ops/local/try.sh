#!/usr/bin/env bash
# Starts the factory on this machine the way the README runs it locally, and leaves the admin UI up.
# The local profile leaves the admin API open, so the Admin token box stays empty.
#
#   ops/local/try.sh           Postgres, Redis, MongoDB, Kafka, the app and the admin UI
#   ops/local/try.sh down      stop the app, the admin UI and those containers, keeping their data
#   ops/local/try.sh down -v   stop them and delete the data
#
# The app is the jar from mvn package -Pall-modules, on the local, jdbc and redis profiles, with
# Kafka for messages. Postgres, Redis, MongoDB and Kafka are the services in compose.yaml.
set -euo pipefail

here=$(cd "$(dirname "$0")" && pwd)
root=$(cd "$here/../.." && pwd)
compose=(docker compose -f "$here/compose.yaml")
run_dir="$root/target/local-try"
app_url="http://127.0.0.1:8080"
ui_url="http://127.0.0.1:5173"

command -v docker >/dev/null || { echo "try: Docker is not installed" >&2; exit 1; }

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
# The jar match needs a trailing *: Spring arguments follow the jar path, and [[ ]] matches the whole line.
ours() {
  local pid=$1
  local cmd
  cmd=$(ps -ww -o command= -p "$pid" 2>/dev/null || true)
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
      echo "try: port ${port} is in use by pid ${pid}, which is not this factory. Left it running." >&2
    fi
  done
}

stop_deploy() {
  stop_recorded "$run_dir/ui.pid"
  stop_recorded "$run_dir/app.pid"
  stop_port 5173
  stop_port 8080
  echo "Stopping the local containers"
  if [[ ${1:-} == -v ]]; then
    "${compose[@]}" down -v
  else
    "${compose[@]}" down
  fi
  local name
  for name in factory-postgres factory-redis factory-mongodb factory-kafka; do
    docker rm -f "$name" >/dev/null 2>&1 || true
  done
}

if [[ ${1:-} == down ]]; then
  shift
  volume=()
  if [[ ${1:-} == -v ]]; then
    volume=(-v)
    shift
  fi
  if [[ $# -gt 0 ]]; then
    echo "try: unknown argument: $1" >&2
    echo "usage: ops/local/try.sh [down [-v]]" >&2
    exit 1
  fi
  stop_deploy "${volume[@]+"${volume[@]}"}"
  exit 0
fi

if [[ $# -gt 0 ]]; then
  echo "try: unknown argument: $1" >&2
  echo "usage: ops/local/try.sh [down [-v]]" >&2
  exit 1
fi

if [[ -z ${JAVA_HOME:-} || ! -x ${JAVA_HOME}/bin/java ]]; then
  if [[ -x ${HOME}/.jenv/versions/25.0.5/bin/java ]]; then
    export JAVA_HOME="${HOME}/.jenv/versions/25.0.5"
  elif [[ -x ${HOME}/.jenv/versions/25/bin/java ]]; then
    export JAVA_HOME="${HOME}/.jenv/versions/25"
  fi
fi
[[ -n ${JAVA_HOME:-} && -x ${JAVA_HOME}/bin/java ]] || { echo "try: set JAVA_HOME to a JDK 25" >&2; exit 1; }
if ! "${JAVA_HOME}/bin/java" -version 2>&1 | grep -q 'version "25'; then
  echo "try: JAVA_HOME is not JDK 25: ${JAVA_HOME}" >&2
  exit 1
fi
command -v npm >/dev/null || { echo "try: npm is not installed; the admin UI needs it" >&2; exit 1; }

echo "Stopping anything already started by this script"
stop_deploy

if (echo >/dev/tcp/127.0.0.1/8080) >/dev/null 2>&1; then
  echo "try: port 8080 is still in use by a process that is not this factory." >&2
  exit 1
fi
if (echo >/dev/tcp/127.0.0.1/5173) >/dev/null 2>&1; then
  echo "try: port 5173 is still in use by a process that is not the admin UI." >&2
  exit 1
fi

echo "Starting Postgres, Redis, MongoDB and Kafka"
"${compose[@]}" up -d --wait

echo "Building the jar with every module"
(cd "$root" && mvn -B -q package -Pall-modules -DskipTests -DskipITs -Dchapters.skip=true)
shopt -s nullglob
jars=("$root"/factory-app/target/factory-app-*.jar)
if [[ ${#jars[@]} -ne 1 ]]; then
  echo "try: expected one application jar in factory-app/target, found ${#jars[@]}" >&2
  exit 1
fi
jar=${jars[0]}

mkdir -p "$run_dir"
echo "Starting the factory on ${app_url}"
nohup "${JAVA_HOME}/bin/java" --add-modules=jdk.incubator.vector --enable-native-access=ALL-UNNAMED \
  -jar "$jar" \
  --spring.profiles.active=local,jdbc,redis \
  --factory.messages.backend=kafka \
  --spring.kafka.bootstrap-servers=localhost:9092 \
  >"$run_dir/app.log" 2>&1 &
echo $! >"$run_dir/app.pid"

ready=0
for _ in $(seq 1 90); do
  if ! kill -0 "$(cat "$run_dir/app.pid")" 2>/dev/null; then
    echo "try: the factory did not stay up. Log: ${run_dir}/app.log" >&2
    exit 1
  fi
  if curl -sf "${app_url}/actuator/health/readiness" >/dev/null; then
    ready=1
    break
  fi
  sleep 2
done
if [[ $ready -ne 1 ]]; then
  echo "try: the factory did not become ready. Log: ${run_dir}/app.log" >&2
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
  echo "try: the admin UI did not start. Last lines of ${run_dir}/ui.log:" >&2
  tail -n 40 "$run_dir/ui.log" >&2 || true
  exit 1
fi

if command -v open >/dev/null; then
  open "${ui_url}"
fi

echo "Factory:  ${app_url}"
echo "Admin UI: ${ui_url}"
echo "Leave the Admin token box empty. The local profile leaves the API open."
echo "Logs:     ${run_dir}/app.log and ${run_dir}/ui.log"
echo "Stop:     ops/local/try.sh down"
