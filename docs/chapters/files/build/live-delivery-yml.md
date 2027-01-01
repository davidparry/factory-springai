# live-delivery.yml

GitHub Actions workflow in `.github/workflows`. Source: [.github/workflows/live-delivery.yml](../../../../.github/workflows/live-delivery.yml).

## The file

Release evidence for the local Ollama delivery profile. Run only on a trusted trunk commit or release tag, with that ref's full SHA. See docs/live-release-evidence.md for runner setup.

Keys:

- `name` = `Live delivery`
- `run-name` = `Chuck local-ollama-chuck at ${{ inputs.candidate_sha }}`
- `on`
- `on.workflow_dispatch`
- `permissions`
- `permissions.contents` = `read`
- `jobs`
- `jobs.candidate`
- `jobs.chuck`

## Training

1. What is `live-delivery.yml` for?
2. Which jobs does `live-delivery.yml` run?
3. What starts `live-delivery.yml`?

### Answers

1. Release evidence for the local Ollama delivery profile.
2. `candidate`, `chuck`.
3. `workflow_dispatch`.
