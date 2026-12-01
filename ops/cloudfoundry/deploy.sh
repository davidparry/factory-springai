#!/usr/bin/env bash
# Pushes the factory to the space cf targets, which must be the one the environment's vars file names,
# as a rolling deployment: Cloud Foundry starts each new instance, waits for its health checks, then
# stops an old one, so work keeps flowing. Without a jar it builds one with the modules the profile
# uses: jdbc, redis and kafka. The version label is the jar's own build.version.
#
# Then it pushes the page a request's link opens, hitl/manifest.yml, from factory-hitl-ui's build,
# which it makes with npm when none is given, and lets only that app reach the factory's port. The
# page's route is the vars file's hitl-route, or factory-hitl-<space> on the org's default domain.
#
#   ops/cloudfoundry/deploy.sh staging|production [path/to/factory-app.jar] [path/to/factory-hitl-ui/dist]
#
# STRATEGY=canary starts one new instance and pauses there, until cf continue-deployment
# factory-springai replaces the rest. cf cancel-deployment factory-springai stops a deployment of
# either kind and goes back to the instances that were running. cf rollback factory-springai
# --version N goes back to an earlier revision; cf revisions factory-springai lists them.
set -euo pipefail

usage() {
  echo "usage: $0 staging|production [jar] [page]" >&2
  exit 2
}

fail() {
  echo "deploy: $*" >&2
  exit 1
}

[[ $# -ge 1 && $# -le 3 ]] || usage
[[ $1 == staging || $1 == production ]] || usage

here=$(cd "$(dirname "$0")" && pwd)
root=$(cd "$here/../.." && pwd)
vars="$here/vars-$1.yml"

command -v cf >/dev/null || fail "the cf CLI is not installed: https://github.com/cloudfoundry/cli"

space=$(sed -n 's/^space: *//p' "$vars")
targeted=$(cf target 2>/dev/null | sed -n 's/^space: *//p') || fail "cf is not logged in: run cf login, then cf target -s $space"
[[ $targeted == "$space" ]] || fail "cf targets space '$targeted', but $1 deploys to '$space': run cf target -s $space"

jar=${2:-}
if [[ -z $jar ]]; then
  echo "Building the jar with jdbc, redis and kafka"
  (cd "$root" && mvn -B -q clean package -pl factory-app -am -DskipTests -Dchapters.skip=true \
    -Dwithout-aws -Dwithout-gcp -Dwithout-modeljars -Dwith-redis -Dwith-kafka)
  jar=$(echo "$root"/factory-app/target/factory-app-*.jar)
fi
[[ -f $jar ]] || fail "no jar at $jar"

version=$(unzip -p "$jar" META-INF/build-info.properties 2>/dev/null | sed -n 's/^build.version=//p') || true
[[ -n $version ]] || fail "$jar has no build.version in META-INF/build-info.properties; build it with mvn package"

page=${3:-}
if [[ -z $page ]]; then
  command -v npm >/dev/null || fail "npm is not installed, and the request page needs building: install Node.js 22, or pass its dist folder"
  echo "Building the request page"
  (cd "$root/factory-hitl-ui" && npm ci --no-audit --no-fund && npm run build)
  page="$root/factory-hitl-ui/dist"
fi
[[ -f $page/index.html ]] || fail "no request page at $page: build factory-hitl-ui with npm run build"

route=$(sed -n 's/^hitl-route: *//p' "$vars")
if [[ -z $route ]]; then
  org=$(cf target | sed -n 's/^org: *//p')
  domain=$(cf curl "/v3/organizations/$(cf org "$org" --guid)/domains/default" \
    | sed -n 's/^ *"name": *"\([^"]*\)".*/\1/p' | head -1)
  [[ -n $domain ]] || fail "org $org has no default domain: set hitl-route in $vars to the request page's route"
  route="factory-hitl-$space.$domain"
fi

echo "Deploying factory-springai $version to $space"
cf push -f "$here/manifest.yml" --vars-file "$vars" --var version="$version" --var hitl-route="$route" -p "$jar" \
  --strategy "${STRATEGY:-rolling}"

app=$(mktemp -d)
trap 'rm -rf "$app"' EXIT
cp "$here"/hitl/{nginx.conf,page.conf,buildpack.yml} "$app"/
cp -R "$page" "$app/public"
echo "Deploying factory-hitl $version to $space on https://$route/r"
cf push -f "$here/hitl/manifest.yml" --vars-file "$vars" --var version="$version" --var hitl-route="$route" -p "$app" \
  --strategy rolling
cf add-network-policy factory-hitl factory-springai --protocol tcp --port 8080
