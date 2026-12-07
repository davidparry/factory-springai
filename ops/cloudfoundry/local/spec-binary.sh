#!/usr/bin/env bash
# The spec harness release binary the laptop run includes. When the harness source is found, a
# binary that is missing, older than that source, or a different version than Cargo.toml is built
# with cargo build --release before this script prints its path. SPEC_HARNESS names the harness
# directory. Otherwise a checkout at ../../github/spec-driven-agentic/harness from this repository,
# or ../spec-driven-agentic/harness, is used. With no source, SPEC_MCP_COMMAND or spec on PATH is
# printed and nothing is built.
set -euo pipefail

here=$(cd "$(dirname "$0")" && pwd)
factory=$(cd "$here/../../.." && pwd)

say() {
  echo "spec-binary: $*" >&2
}

harness_dir() {
  if [[ -n ${SPEC_HARNESS:-} ]]; then
    printf '%s\n' "$SPEC_HARNESS"
    return
  fi
  local candidate
  for candidate in \
    "$factory/../../github/spec-driven-agentic/harness" \
    "$factory/../spec-driven-agentic/harness"
  do
    if [[ -f "$candidate/Cargo.toml" ]]; then
      printf '%s\n' "$candidate"
      return
    fi
  done
}

package_version() {
  awk '/^\[package\]/{in_package=1} in_package && /^version = /{gsub(/"/, "", $3); print $3; exit}' "$1/Cargo.toml"
}

binary_version() {
  "$1" -V | awk '{print $NF}'
}

source_is_newer() {
  local harness=$1
  local binary=$2
  local sources=("$harness/src" "$harness/Cargo.toml")
  if [[ -f "$harness/Cargo.lock" ]]; then
    sources+=("$harness/Cargo.lock")
  fi
  [[ -n $(find "${sources[@]}" -type f -newer "$binary" -print -quit) ]]
}

existing_binary() {
  if [[ -n ${SPEC_MCP_COMMAND:-} && -x ${SPEC_MCP_COMMAND} ]]; then
    printf '%s\n' "$SPEC_MCP_COMMAND"
    return
  fi
  command -v spec || true
}

harness=$(harness_dir || true)
if [[ -z ${harness} || ! -f ${harness}/Cargo.toml ]]; then
  binary=$(existing_binary)
  if [[ -z ${binary} ]]; then
    say "the spec harness source and binary were not found. Set SPEC_HARNESS, or install spec."
    exit 1
  fi
  say "harness source was not found, so this binary was not rebuilt: ${binary}"
  printf '%s\n' "$binary"
  exit 0
fi

wanted=$(package_version "$harness")
if [[ -z ${wanted} ]]; then
  say "Cargo.toml in ${harness} has no package version"
  exit 1
fi

release="$harness/target/release/spec"
build=0
if [[ ! -x ${release} ]]; then
  say "no release binary at ${release}"
  build=1
else
  have=$(binary_version "$release")
  if [[ ${have} != "$wanted" ]]; then
    say "release binary is ${have} and Cargo.toml is ${wanted}"
    build=1
  elif source_is_newer "$harness" "$release"; then
    say "harness source is newer than ${release}"
    build=1
  fi
fi

if [[ ${build} == 1 ]]; then
  command -v cargo >/dev/null || { say "cargo is not installed, so spec ${wanted} cannot be built"; exit 1; }
  say "building spec ${wanted}"
  (cd "$harness" && cargo build --release)
fi

if [[ ! -x ${release} ]]; then
  say "cargo build --release did not write ${release}"
  exit 1
fi
printf '%s\n' "$release"
