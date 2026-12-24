# Shared by the two laptop launchers after Compose starts. Read the actual published ports so
# the app and printed inbox URL follow both shell and Compose .env overrides.
configure_local_services() {
  local bindings=$1
  shift
  local postgres prometheus smtp mailpit
  postgres=$("$@" port postgres 5432) || return
  prometheus=$("$@" port prometheus 9090) || return
  smtp=$("$@" port mailpit 1025) || return
  mailpit=$("$@" port mailpit 8025) || return

  export FACTORY_PROMETHEUS_URL="${FACTORY_PROMETHEUS_URL:-http://127.0.0.1:${prometheus##*:}}"
  export SPRING_MAIL_HOST="${SPRING_MAIL_HOST:-localhost}"
  export SPRING_MAIL_PORT="${SPRING_MAIL_PORT:-${smtp##*:}}"
  mailpit_url="http://127.0.0.1:${mailpit##*:}"

  # Only the local Postgres host port changes; keep the other bindings as written.
  VCAP_SERVICES=$(sed "s/\"port\": \"5432\"/\"port\": \"${postgres##*:}\"/" "$bindings") || return
  export VCAP_SERVICES
}
