# live.yml

GitHub Actions workflow in `.github/workflows`. Source: [.github/workflows/live.yml](../../../../.github/workflows/live.yml).

## The file

Runs the live suites that fit on a GitHub runner, every Monday and by hand: the input screen, the judge and their tokenizers on Qwen3 8B inside the JVM. Each job downloads the 5 GB of weights and runs inference on the runner's CPU, so the screen's job takes over an hour. The Ollama suites need a developer's machine or a provisioned runner (see live-delivery.yml). Release deploys require a passing run at the release candidate SHA (deploy.yml).

Keys:

- `name` = `Live models`
- `on`
- `on.schedule`
- `on.workflow_dispatch`
- `permissions`
- `permissions.contents` = `read`
- `jobs`
- `jobs.modeljars`: The screen's labelled texts in one job, and the judge's golden set with the tokenizers in the other, so each stays well inside the six hours GitHub allows a job.

## Training

1. What is `live.yml` for?
2. Which jobs does `live.yml` run?
3. What starts `live.yml`?

### Answers

1. Runs the live suites that fit on a GitHub runner, every Monday and by hand: the input screen, the judge and their tokenizers on Qwen3 8B inside the JVM.
2. `modeljars`.
3. `schedule`, `workflow_dispatch`.
