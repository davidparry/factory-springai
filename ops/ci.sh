#!/usr/bin/env bash
# Runs the jobs in ci.yml on this machine, one after another, then increments the patch version.
# A production deploy builds that version: ci.yml's release job increments the same way after the
# jobs pass on trunk, and deploy.yml builds the commit without incrementing again.
#
#   ops/ci.sh         verify, Redis on Valkey and Redis 7.0, the Cloud Foundry jar, every E2E stack, both UI suites, then the next patch version
#   ops/ci.sh --bump   increment the patch version only, which the release job runs after those jobs pass
#
# The version moves in every module POM, the admin UI's package, the sample in adding-a-backend.md
# and the advisory line in factory-gaps.md, and the book is regenerated. Commit the result as
# Release <version>. A push whose message starts with "Release " does not increment again.
set -euo pipefail

here=$(cd "$(dirname "$0")" && pwd)
root=$(cd "$here/.." && pwd)

use_jdk_25() {
  if [[ -n ${JAVA_HOME:-} && -x ${JAVA_HOME}/bin/java ]] \
      && "${JAVA_HOME}/bin/java" -version 2>&1 | grep -q 'version "25'; then
    return 0
  fi
  if [[ -x ${HOME}/.jenv/versions/25.0.5/bin/java ]]; then
    export JAVA_HOME="${HOME}/.jenv/versions/25.0.5"
  elif [[ -x ${HOME}/.jenv/versions/25/bin/java ]]; then
    export JAVA_HOME="${HOME}/.jenv/versions/25"
  fi
  [[ -n ${JAVA_HOME:-} && -x ${JAVA_HOME}/bin/java ]] || { echo "ci: set JAVA_HOME to a JDK 25" >&2; exit 1; }
  if ! "${JAVA_HOME}/bin/java" -version 2>&1 | grep -q 'version "25'; then
    echo "ci: JAVA_HOME is not JDK 25: ${JAVA_HOME}" >&2
    exit 1
  fi
}

# The next patch version, written into the POMs and the files that name this project's version.
bump_version() {
  use_jdk_25
  command -v python3 >/dev/null || { echo "ci: python3 is not installed" >&2; exit 1; }
  local current next
  current=$(JAVA_HOME="$JAVA_HOME" mvn -B -q -f "$root/pom.xml" help:evaluate -Dexpression=project.version -DforceStdout)
  [[ $current =~ ^([0-9]+)\.([0-9]+)\.([0-9]+)$ ]] || { echo "ci: the project version is not a patch version: ${current}" >&2; exit 1; }
  next="${BASH_REMATCH[1]}.${BASH_REMATCH[2]}.$((BASH_REMATCH[3] + 1))"
  echo "Version ${current} -> ${next}"
  python3 - "$root" "$current" "$next" <<'PY'
import pathlib, sys
root, current, nxt = sys.argv[1:]
root = pathlib.Path(root)
pom_tag = f"<version>{current}</version>"
pom_next = f"<version>{nxt}</version>"
for pom in root.rglob("pom.xml"):
    if any(part in {"target", "node_modules", ".git"} for part in pom.parts):
        continue
    text = pom.read_text()
    if pom_tag not in text:
        continue
    pom.write_text(text.replace(pom_tag, pom_next))
    print(pom.relative_to(root))
ui = root / "factory-admin-ui"
for name in ("package.json", "package-lock.json"):
    path = ui / name
    text = path.read_text()
    needle = f'"version": "{current}"'
    found = text.count(needle)
    if name == "package-lock.json" and found != 2:
        sys.exit(f"ci: {path.relative_to(root)} has {found} version fields, expected 2")
    if name == "package.json" and found != 1:
        sys.exit(f"ci: {path.relative_to(root)} has {found} version fields, expected 1")
    path.write_text(text.replace(needle, f'"version": "{nxt}"'))
    print(path.relative_to(root))
guide = root / "docs" / "adding-a-backend.md"
text = guide.read_text()
if pom_tag not in text:
    sys.exit(f"ci: {guide.relative_to(root)} has no {pom_tag}")
guide.write_text(text.replace(pom_tag, pom_next, 1))
print(guide.relative_to(root))
gaps = root / "docs" / "factory-gaps.md"
text = gaps.read_text()
old = f"Advisory note for `factory-springai` {current}."
if old not in text:
    sys.exit(f"ci: {gaps.relative_to(root)} has no advisory line for {current}")
gaps.write_text(text.replace(old, f"Advisory note for `factory-springai` {nxt}.", 1))
print(gaps.relative_to(root))
PY
  (cd "$root" && "$JAVA_HOME/bin/java" factory-app/src/docs/Chapters.java write .)
  (cd "$root" && "$JAVA_HOME/bin/java" factory-app/src/docs/Chapters.java check .)
  echo "Version is ${next}. Commit it as: Release ${next}"
}

if [[ ${1:-} == --bump ]]; then
  if [[ $# -gt 1 ]]; then
    echo "ci: unknown argument: $2" >&2
    echo "usage: ops/ci.sh [--bump]" >&2
    exit 1
  fi
  bump_version
  exit 0
fi
if [[ $# -gt 0 ]]; then
  echo "ci: unknown argument: $1" >&2
  echo "usage: ops/ci.sh [--bump]" >&2
  exit 1
fi

use_jdk_25
command -v docker >/dev/null || { echo "ci: Docker is not installed" >&2; exit 1; }
command -v npm >/dev/null || { echo "ci: npm is not installed" >&2; exit 1; }
export JAVA_HOME

step() {
  echo
  echo "=== $1 ==="
  shift
  (cd "$root" && "$@")
}

step "verify" mvn -B -fae verify -Pall-modules -Dchapters.mode=check

step "install for redis on valkey" mvn -B install -DskipTests -DskipITs -pl backends/factory-redis -am
step "redis on valkey" mvn -B verify -pl backends/factory-redis -Dredis.server=valkey

step "install for redis on redis 7.0" mvn -B install -DskipTests -DskipITs -pl backends/factory-redis -am
step "redis on redis 7.0" mvn -B verify -pl backends/factory-redis -Dredis.server=redis-7.0

step "cloudfoundry jar" mvn -B verify -pl factory-app -am -Dchapters.skip=true -Dbackends.coverage.skip=true \
  -Dwithout-aws -Dwithout-gcp -Dwithout-modeljars -Dwith-redis -Dwith-kafka \
  -Dtest=NoSuchUnitTest -Dsurefire.failIfNoSpecifiedTests=false \
  -Dit.test=PackagedJarIT -Dfailsafe.failIfNoSpecifiedTests=false

redis_for() {
  case $1 in
    obsidian) printf '%s' valkey ;;
    cloudfoundry) printf '%s' redis-7.0 ;;
    *) printf '%s' redis ;;
  esac
}

stacks=(
  aws gcp azure redis obsidian mongodb
  local local-jdbc local-jdbc-redis local-jdbc-obsidian
  local-redis-obsidian local-redis local-obsidian
  mix cloudfoundry
)
for stack in "${stacks[@]}"; do
  step "e2e (${stack})" mvn -B verify -Pe2e -Pall-modules -Dstack="$stack" \
    -Dredis.server="$(redis_for "$stack")" -Dchapters.skip=true
done

ui() {
  local dir=$1
  echo
  echo "=== ${dir} ==="
  (
    cd "$root/$dir"
    npm ci
    npm run build
    npx playwright install chromium
    npm test
  )
}
ui factory-admin-ui
ui factory-hitl-ui

echo
echo "=== version ==="
bump_version
