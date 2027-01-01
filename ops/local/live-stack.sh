#!/usr/bin/env bash
# Starts the factory on this machine against real engines and the local Ollama judge, then runs
# the live admin UI and the Ollama integration tests. It does not use an in-memory board,
# context, lock, long-term memory, spend, message, archive, or secret backend.
#
#   ops/local/live-stack.sh    Redis, Kafka, Floci AWS, the jar, the live admin UI, then the Ollama tests
#
# Run it after the jar exists: mvn verify -Pall-modules. Ollama must already be listening on
# 127.0.0.1:11434 with qwen3:8b-q4_K_M and qwen3.6:35b-a3b-coding-mtp-q4_K_M pulled. This script
# does not download those weights.
#
# What it starts. Redis 8.6 holds the board, contexts, locks, long-term memory and spend, with
# append-only on, from ops/local/compose.yaml. Kafka 4.2 carries run messages and board events.
# Floci, the image TestImages pins, stands in for AWS on 127.0.0.1:4566 and checks SigV4, so the
# archive and secrets never call Amazon. The jar uses redis, aws and ollama-judge, plus the
# client and git profiles for the pet-store checkout.
# Spend is kept on Redis and design uses the local coding model. Unit-test drafts include source
# files and Cucumber glue, so that agent gets a larger reply and a 131072-token window: half of
# 65536 left 14128 tokens for the prompt after the reply and tool results were reserved, and a
# retry note pushed a live call over that ceiling.
# The factory starts without ANTHROPIC_API_KEY. These profiles require an admin token and a run
# token. The script keeps them in target/live-stack/admin.token and runs.token and does not print
# them. live-ui.sh reads the admin token. The admin UI
# is the Vite server live-ui.sh starts on 127.0.0.1:5173, which proxies /api to the factory on
# 8080. The script leaves Redis, Kafka, Floci and the factory running.
#
# What it runs after that. live-ui.sh submits the pet-adoption requirement, answers intake and
# workflow gates as needed, and waits for verified workflow delivery. Independently,
# mvn verify -Pollama runs the *OllamaIT classes. Those tests boot their own Spring contexts
# and do not use this script's Redis, Kafka or Floci. Both results are reported, even if the
# Admin stack fails to start. Either failure makes this script fail.
#
# What it does not run. It does not start Postgres, so the improvement replay stays in the
# process: that store is memory or jdbc, and jdbc needs Postgres. It does not start the stacks
# whose board, contexts, locks, long-term memory or spend is the in-process memory backend
# (local, local-jdbc, local-redis, local-obsidian, local-jdbc-redis, local-jdbc-obsidian,
# local-redis-obsidian, mix). It does not run FactoryStackE2EIT, which scripts the model.
# It does not run DesignAnthropicIT or anything that needs ANTHROPIC_API_KEY. It does not run
# the ModelJars in-JVM judge (-Pmodeljars). It does not run CI, a Cloud Foundry foundation, or
# a real AWS, GCP or Azure account. The screen stays on its phrase list, which is the
# ollama-judge profile, and is not a stored backend.
set -euo pipefail

here=$(cd "$(dirname "$0")" && pwd)
root=$(cd "$here/../.." && pwd)
export JAVA_HOME="${JAVA_HOME:-$HOME/.jenv/versions/25}"
export PATH="${JAVA_HOME}/bin:${HOME}/.local/share/fnm/aliases/default/bin:/opt/homebrew/bin:${PATH}"

floci_image="floci/floci@sha256:62bf4e3066e91e3ae18c3e9c1a0a89f0c4ea3a20c37aa900f588fb0991316abd"
decision_model="qwen3:8b-q4_K_M"
design_model="qwen3.6:35b-a3b-coding-mtp-q4_K_M"
run_dir="$root/target/live-stack"
app_log="$run_dir/factory.log"
pid_file="$run_dir/factory.pid"

die() {
  echo "live-stack: $*" >&2
  exit 1
}

wait_until() {
  local label=$1
  shift
  local attempt
  for attempt in $(seq 1 60); do
    if "$@"; then
      return 0
    fi
    sleep 2
  done
  echo "live-stack: $label did not become ready" >&2
  return 1
}

require_ollama() {
  local tags
  tags=$(curl -sf "http://127.0.0.1:11434/api/tags") || die "Ollama is not listening on 127.0.0.1:11434"
  local model
  for model in "$decision_model" "$design_model"; do
    printf '%s' "$tags" | grep -q "\"name\":\"${model}\"" \
      || die "Ollama has not pulled ${model}. Run: ollama pull ${model}"
  done
}

require_jar() {
  local jars=()
  local jar
  for jar in "$root"/factory-app/target/factory-app-*.jar; do
    [[ -f "$jar" ]] || continue
    jars+=("$jar")
  done
  [[ ${#jars[@]} -eq 1 ]] || die "expected one factory-app jar in factory-app/target; build with: mvn verify -Pall-modules"
  printf '%s\n' "${jars[0]}"
}

mcp_jar() {
  local module=$1 version=$2
  local jar="$root/$module/target/$module-$version.jar"
  [[ -f "$jar" ]] || die "missing $jar; build with: mvn verify -Pall-modules"
  printf '%s\n' "$jar"
}

backends_are_live() {
  python3 -c '
import json, sys
info = json.load(sys.stdin)["factory"]["backends"]
wanted = {
    "board": "redis",
    "context": "redis",
    "long-term": "redis",
    "locks": "redis",
    "spend": "redis",
    "messages": "kafka",
    "archive": "aws",
    "secrets": "aws",
}
bad = [f"{name}={info.get(name)!r}" for name, expect in wanted.items() if info.get(name) != expect]
events = info.get("events")
if events != ["kafka"]:
    bad.append(f"events={events!r}")
if bad:
    print(" ".join(bad), file=sys.stderr)
    sys.exit(1)
print(" ".join(f"{name}={info[name]}" for name in list(wanted) + ["events"]))
'
}

start_engines() {
  docker compose -f "$root/ops/local/compose.yaml" up -d redis kafka
  if ! docker ps -a --format '{{.Names}}' | grep -qx factory-floci; then
    docker run -d --name factory-floci \
      -p 127.0.0.1:4566:4566 \
      -e FLOCI_AUTH_VALIDATE_SIGNATURES=true \
      "$floci_image" >/dev/null
  fi
  docker start factory-floci >/dev/null
  wait_until "Redis" bash -c 'docker exec factory-redis redis-cli ping | grep -q PONG'
  wait_until "Kafka" bash -c 'docker exec factory-kafka /opt/kafka/bin/kafka-broker-api-versions.sh --bootstrap-server localhost:9092 >/dev/null 2>&1'
  # This image's /_floci/health answers 200 with the service list. It does not include a ready field.
  wait_until "Floci" bash -c 'curl -sf http://127.0.0.1:4566/_floci/health >/dev/null'
}

start_factory() {
  local jar=$1
  local version=${jar##*/factory-app-}
  version=${version%.jar}
  local git_jar client_jar
  git_jar=$(mcp_jar factory-git-mcp "$version")
  client_jar=$(mcp_jar factory-client-mcp "$version")
  mkdir -p "$run_dir"
  if [[ -f "$pid_file" ]] && kill -0 "$(cat "$pid_file")" 2>/dev/null; then
    kill "$(cat "$pid_file")" 2>/dev/null || true
    wait_until "the previous factory to stop" bash -c '! curl -sf http://127.0.0.1:8080/actuator/health >/dev/null'
  fi
  if curl -sf "http://127.0.0.1:8080/actuator/health" >/dev/null; then
    die "port 8080 is already in use. Stop that process, then retry."
  fi
  # Maven rebuilds the reactor later; keep the running JVM's archives off those build paths.
  local runtime="$run_dir/jars"
  mkdir -p "$runtime"
  cp "$jar" "$git_jar" "$client_jar" "$runtime/"
  if [[ ! -s "$run_dir/admin.token" ]]; then
    openssl rand -hex 24 >"$run_dir/admin.token"
  fi
  if [[ ! -s "$run_dir/runs.token" ]]; then
    openssl rand -hex 24 >"$run_dir/runs.token"
  fi
  local admin_token runs_token
  admin_token=$(cat "$run_dir/admin.token")
  runs_token=$(cat "$run_dir/runs.token")
  # nohup so the factory keeps listening after this script exits. The commit hook calls live-ui.sh on its own.
  nohup env -u ANTHROPIC_API_KEY FACTORY_ADMIN_TOKEN="$admin_token" FACTORY_RUNS_TOKEN="$runs_token" \
    GIT_MCP_COMMAND="$JAVA_HOME/bin/java" GIT_MCP_JAR="$runtime/${git_jar##*/}" \
    CLIENT_MCP_COMMAND="$JAVA_HOME/bin/java" CLIENT_MCP_JAR="$runtime/${client_jar##*/}" \
    "$JAVA_HOME/bin/java" -jar "$runtime/${jar##*/}" \
    --spring.profiles.active=redis,aws,ollama-judge,git-mcp,client-mcp \
    --factory.sandbox.root="$run_dir/checkouts" \
    --factory.requirements.directory="$run_dir/requirements" \
    --factory.memory.backend=redis \
    --factory.spend.backend=redis \
    --factory.messages.backend=kafka \
    --factory.memory.events.backends=kafka \
    --spring.kafka.bootstrap-servers=localhost:9092 \
    --factory.aws.endpoint=http://127.0.0.1:4566 \
    --factory.aws.region=us-east-1 \
    --factory.aws.access-key=test \
    --factory.aws.secret-key=test \
    --factory.models.design.provider=ollama \
    --factory.models.design.model="$design_model" \
    --factory.models.design.effort= \
    --factory.models.design.prompt-cache=off \
    --factory.models.design.max-tokens=4096 \
    --factory.models.review.provider=ollama \
    --factory.models.review.model="$design_model" \
    --factory.models.review.max-tokens=4096 \
    --factory.models.review.fallbacks= \
    '--factory.models.agents.[tests.unit].max-tokens=16384' \
    '--factory.models.agents.[tests.unit].num-ctx=131072' \
    >"$app_log" 2>&1 &
  echo $! >"$pid_file"
  local attempt
  for attempt in $(seq 1 60); do
    if ! kill -0 "$(cat "$pid_file")" 2>/dev/null; then
      echo "live-stack: the factory stopped" >&2
      tail -n 40 "$app_log" >&2 || true
      exit 1
    fi
    if curl -sf "http://127.0.0.1:8080/actuator/health" >/dev/null; then
      break
    fi
    if [[ "$attempt" -eq 60 ]]; then
      echo "live-stack: the factory did not become ready" >&2
      tail -n 40 "$app_log" >&2 || true
      exit 1
    fi
    sleep 2
  done
  local reported
  if ! reported=$(curl -sf "http://127.0.0.1:8080/actuator/info" | backends_are_live); then
    echo "live-stack: the factory did not start on the live backends" >&2
    tail -n 80 "$app_log" >&2 || true
    exit 1
  fi
  echo "live-stack: $reported"
}

cd "$root"
set +e
(
  set -e
  command -v docker >/dev/null || die "Docker is not installed"
  command -v java >/dev/null || die "JDK 25 is not on JAVA_HOME ($JAVA_HOME)"
  require_ollama
  jar=$(require_jar)
  start_engines
  start_factory "$jar"
  FACTORY_ADMIN_TOKEN="$(<"$run_dir/admin.token")" "$root/ops/local/live-ui.sh"
)
admin_status=$?
env -u ANTHROPIC_API_KEY mvn verify -Pollama -Pall-modules -pl factory-app -am \
  -Dchapters.skip=true -DskipTests -DskipITs=false -Djacoco.check.skip=true
ollama_status=$?
set -e

printf 'live-stack: Admin UI exit=%d; Ollama suite exit=%d\n' "$admin_status" "$ollama_status"
(( admin_status == 0 && ollama_status == 0 ))
