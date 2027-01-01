# Live release evidence

Tagged deploys require CI, ModelJars screen and judge, and the real Chuck delivery test to pass at
the **tag's commit SHA**. A weekly ModelJars pass at another commit, the scripted E2E matrix, and
the live Admin UI are separate signals. The Chuck gate proves `local-ollama-chuck` only: Spring
profiles `local,ollama-judge,git-mcp,client-mcp`, real Ollama judge and coder, and real checkout
and spec processes. It does not qualify a Cloud Foundry backend or an Anthropic profile.

## Set up the runner

- Register a dedicated self-hosted runner with label `factory-ollama-delivery`. Allow only trusted
  trunk and release tags in the `live-delivery` environment; do not share the runner with PR jobs.
- Provide Bash, Git, Maven, Python 3 and enough memory, disk and compute for the pinned Ollama
  models and their context windows. Keep Ollama running at `127.0.0.1:11434`, and pull
  `qwen3:8b-q4_K_M` and `qwen3.6:35b-a3b-coding-mtp-q4_K_M`. Setup Java provides JDK 25; the runner
  must be able to clone `davidparry/petstore-factory` and reach the build dependencies.
- No paid model keys are needed. The gate builds the spec, git and client MCP code from the
  candidate, and Chuck fails if the local delivery prerequisites are missing. Failsafe reruns
  remain visible in the XML and summary, but a skipped, missing or rerun pass does not qualify.

## Run a candidate

When `CF_DEPLOY=true`, CI explicitly dispatches CI and ModelJars on the version-bump commit it
pushes with `GITHUB_TOKEN`; that push does not itself schedule those workflows. Chuck is
dispatched by the release operator. Use `trunk` while it still points at the bump, or use the
candidate's release tag once trunk advances. Dispatching with a moved ref fails the SHA check.

```bash
ref=trunk                         # or the candidate's vX.Y.Z tag
git fetch origin --tags
sha=$(git rev-parse 'origin/trunk^{commit}')  # use "$ref^{commit}" for a tag
gh workflow run live-delivery.yml --ref "$ref" -f candidate_sha="$sha"

# If the automatic dispatch missed, or a run needs to be started again:
gh workflow run ci.yml --ref "$ref" -f candidate_sha="$sha"
gh workflow run live.yml --ref "$ref" -f candidate_sha="$sha"
```

Use the version-bump SHA, not the pre-bump SHA. If a tag triggered Deploy before the evidence was
ready, rerun that tagged Deploy after all three workflows pass.
Use the Chuck job summary and Failsafe artifact to inspect the profile, test counts and GitHub
run attempt. A clean local checkout can reproduce Chuck with `bash ops/local/live-delivery.sh
"$sha"` on a host with the same prerequisites, but only the workflow counts for tagged Deploy.
