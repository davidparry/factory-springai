#!/usr/bin/env bash
# Creates the six user-provided services the factory binds to, in the space cf targets, which must
# be the one the environment's vars file names. Postgres and Redis are yours: Cloud SQL and
# Memorystore on GCP, Azure Database and Azure Cache, Amazon RDS and ElastiCache, or the containers
# on a laptop. Run it again whenever a credential changes. A service is replaced whole when its
# variables are set, so set all of them, and left alone when they are not.
#
#   DB_HOSTNAME=10.0.0.5 DB_NAME=factory DB_USERNAME=factory DB_PASSWORD=... \
#   DB_SSLROOTCERT="$(cat server-ca.pem)" \
#   REDIS_URI=rediss://:secret@10.0.0.6:6379 REDIS_TLS_CA="$(cat redis-ca.pem)" \
#   KAFKA_BOOTSTRAP_SERVERS=pkc-a1b2c.eu-central-1.aws.confluent.cloud:9092 \
#   KAFKA_USERNAME=... KAFKA_PASSWORD=... \
#   LLM_ANTHROPIC_API_KEY=... LLM_OPENAI_API_KEY=... OLLAMA_URL=https://ollama.example.com \
#   ops/cloudfoundry/create-services.sh staging
#
# The model keys are not ANTHROPIC_API_KEY and OPENAI_API_KEY, so the keys a shell holds for running
# the app locally never end up in a binding by accident. Kafka speaks SASL_SSL with PLAIN unless
# KAFKA_SECURITY_PROTOCOL and KAFKA_SASL_MECHANISM say otherwise; for SCRAM, set
# KAFKA_SASL_JAAS_CONFIG to the provider's whole sasl.jaas.config line instead of the username and
# password. Postgres defaults to port 5432 and sslmode verify-full. Set DB_SSLMODE=disable only
# where the server has no TLS, as the laptop's containers do.
#
# factory-admin holds the admin API's token and the run API's token. The script makes each the first
# time and never prints them; cf env factory-springai shows them to Space Developers. ADMIN_TOKEN
# and RUNS_TOKEN replace them, and replacing the service needs both, because a user-provided service
# is replaced whole. They are not FACTORY_ADMIN_TOKEN and FACTORY_RUNS_TOKEN, for the reason the
# model keys are not ANTHROPIC_API_KEY.
set -euo pipefail

usage() {
  echo "usage: $0 staging|production" >&2
  exit 2
}

fail() {
  echo "create-services: $*" >&2
  exit 1
}

[[ $# -eq 1 ]] || usage
case $1 in
  staging|production) ;;
  *) usage ;;
esac

command -v cf >/dev/null || fail "the cf CLI is not installed: https://github.com/cloudfoundry/cli"
command -v jq >/dev/null || fail "jq is not installed"
command -v openssl >/dev/null || fail "openssl is not installed"

here=$(cd "$(dirname "$0")" && pwd)
space=$(sed -n 's/^space: *//p' "$here/vars-$1.yml")
targeted=$(cf target 2>/dev/null | sed -n 's/^space: *//p') || fail "cf is not logged in: run cf login, then cf target -s $space"
[[ $targeted == "$space" ]] || fail "cf targets space '$targeted', but $1 lives in '$space': run cf target -s $space"

exists() {
  cf service "$1" >/dev/null 2>&1
}

credentials=$(mktemp)
trap 'rm -f "$credentials"' EXIT

# The credentials go through a file, so they never show in the process list.
user_provided() {
  local name=$1 json=$2 variables=$3
  if [[ $json == '{}' ]]; then
    exists "$name" || fail "$name does not exist yet: set $variables to create it"
    echo "$name: $variables unset, left as it is"
    return
  fi
  printf '%s' "$json" > "$credentials"
  if exists "$name"; then
    cf update-user-provided-service "$name" -p "$credentials"
    echo "$name: replaced; restart factory-springai to read it"
  else
    cf create-user-provided-service "$name" -p "$credentials"
  fi
}

kafka='{}'
if [[ -n ${KAFKA_BOOTSTRAP_SERVERS:-} ]]; then
  if [[ ${KAFKA_SECURITY_PROTOCOL:-SASL_SSL} == SASL_* && -z ${KAFKA_SASL_JAAS_CONFIG:-} \
    && (-z ${KAFKA_USERNAME:-} || -z ${KAFKA_PASSWORD:-}) ]]; then
    fail "Kafka over SASL needs KAFKA_USERNAME and KAFKA_PASSWORD, or KAFKA_SASL_JAAS_CONFIG"
  fi
  kafka=$(jq -cn --arg servers "$KAFKA_BOOTSTRAP_SERVERS" --arg protocol "${KAFKA_SECURITY_PROTOCOL:-}" \
    --arg mechanism "${KAFKA_SASL_MECHANISM:-}" --arg jaas "${KAFKA_SASL_JAAS_CONFIG:-}" \
    --arg username "${KAFKA_USERNAME:-}" --arg password "${KAFKA_PASSWORD:-}" \
    '{"bootstrap-servers": $servers, "security-protocol": $protocol, "sasl-mechanism": $mechanism,
      "sasl-jaas-config": $jaas, username: $username, password: $password} | with_entries(select(.value != ""))')
fi

llm=$(jq -cn --arg anthropic "${LLM_ANTHROPIC_API_KEY:-}" --arg openai "${LLM_OPENAI_API_KEY:-}" \
  '{"anthropic-api-key": $anthropic, "openai-api-key": $openai} | with_entries(select(.value != ""))')

ollama=$(jq -cn --arg url "${OLLAMA_URL:-}" '{url: $url} | with_entries(select(.value != ""))')

db='{}'
if [[ -n ${DB_HOSTNAME:-} ]]; then
  if [[ -z ${DB_NAME:-} || -z ${DB_USERNAME:-} || -z ${DB_PASSWORD:-} ]]; then
    fail "Postgres needs DB_HOSTNAME, DB_NAME, DB_USERNAME and DB_PASSWORD"
  fi
  db=$(jq -cn --arg hostname "$DB_HOSTNAME" --arg port "${DB_PORT:-5432}" --arg dbname "$DB_NAME" \
    --arg username "$DB_USERNAME" --arg password "$DB_PASSWORD" --arg sslmode "${DB_SSLMODE:-}" \
    --arg sslrootcert "${DB_SSLROOTCERT:-}" \
    '{hostname: $hostname, port: $port, dbname: $dbname, username: $username, password: $password,
      sslmode: $sslmode, sslrootcert: $sslrootcert} | with_entries(select(.value != ""))')
fi

redis='{}'
if [[ -n ${REDIS_URI:-} ]]; then
  redis=$(jq -cn --arg uri "$REDIS_URI" --arg ssl "${REDIS_SSL:-}" --arg ca "${REDIS_TLS_CA:-}" \
    '{uri: $uri, ssl: $ssl, tls: (if $ca == "" then null else {ca: $ca} end)}
     | with_entries(select(.value != null and .value != ""))')
fi

# Made only while factory-admin does not exist: a new token would lock out whoever holds the old one.
admin='{}'
token=''
runs=''
if [[ -n ${ADMIN_TOKEN:-} || -n ${RUNS_TOKEN:-} ]]; then
  [[ -n ${ADMIN_TOKEN:-} && -n ${RUNS_TOKEN:-} ]] \
    || fail "replacing factory-admin needs both ADMIN_TOKEN and RUNS_TOKEN"
  admin=$(jq -cn --arg token "$ADMIN_TOKEN" --arg runs "$RUNS_TOKEN" '{token: $token, "runs-token": $runs}')
elif ! exists factory-admin; then
  token=$(openssl rand -hex 16)
  runs=$(openssl rand -hex 16)
  admin=$(jq -cn --arg token "$token" --arg runs "$runs" '{token: $token, "runs-token": $runs}')
fi

user_provided factory-db "$db" "DB_HOSTNAME, DB_NAME, DB_USERNAME and DB_PASSWORD"
user_provided factory-redis "$redis" "REDIS_URI"
user_provided factory-kafka "$kafka" "KAFKA_BOOTSTRAP_SERVERS"
user_provided factory-llm "$llm" "LLM_ANTHROPIC_API_KEY or LLM_OPENAI_API_KEY"
user_provided factory-ollama "$ollama" "OLLAMA_URL"
user_provided factory-admin "$admin" "ADMIN_TOKEN and RUNS_TOKEN"
if [[ -n $token ]]; then
  echo "factory-admin: made an admin token and a run token; cf env factory-springai shows them once the app is pushed"
fi
