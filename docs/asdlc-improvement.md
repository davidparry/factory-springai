# Judging a stopped pass

`REQ-1` has stopped. The caller already has the factory status. On another thread, a worker leases the recording and decides whether any file should change. Follow that judgment until it is stored, including the two outcomes that leave it stored and unpublished.

## The recording is not the judgment

[ImprovementRunObserver](chapters/adapter/improvement/ImprovementRunObserver.md) opens a row before the factory pass and leaves it pending when the pass stops. [Replay](chapters/adapter/improvement/Replay.md) appends screen decisions, model turns, and tool calls. Prompt text is not logged. The improvement agents' own calls are not appended, and they cannot start another factory pass. A row with no turns is discarded. A wake-up that fails still leaves the row pending. The worker polls about once a second, so a lost wake is not a lost judgment.

[ImprovementWorker](chapters/adapter/improvement/ImprovementWorker.md) holds a pending pass for five minutes. A crash leaves the row to be leased again once that lease ends. Rows older than `factory.improvement.retention-days` (90) are swept. The worker runs while `factory.improvement.enabled` is true.

## Triage, one draft, one review

[GraphImprovementWorkflow](chapters/adapter/graph/GraphImprovementWorkflow.md) runs the judgment as a Spring AI Agent graph. Triage, draft, and review are subagents on the decision model, or on `factory.models.agents.improvement.*` when that override is set. Each one is asked for the JSON its reply schema names, and it sees only its own request, so the board stays the only history. [ImprovementPrompts](chapters/adapter/graph/ImprovementPrompts.md) writes the requests and holds the allowlist.

1. Triage names the factory agent that failed, a verdict of `met`, `partial`, or `missed`, and a [change kind](chapters/domain/improvement/ChangeKind.md). It may not name `improvement.triage`, `improvement.draft`, or `improvement.review`. A reply that names no agent, or is not that JSON, is stored as `missed` and `instruction`. That includes a reply with prose around its JSON.
2. `instruction` and `none` are stored for a person. Draft and review do not run, and the publisher is not called.
3. `pack`, `code`, and `configuration` are publishable. Draft writes the files. Review accepts or rejects them. A rejection, or a path that fails the allowlist, is drafted once more and reviewed once more, by a second draft and review node. A draft or review reply that is not its JSON reads as `The draft reply was not JSON.` or `The review reply was not JSON.`, which review rejects.
4. Still rejected after that redraft: the stored kind becomes `instruction`, the note is `review rejected the draft`, and the publisher is not called.

Review is a second pass, not an independent one. Triage, draft and review run on the `decision` role, which readiness, the catalog and traceability also use, so the model that reviews a change can be the model whose output failed. The allowlist and the review's instructions live in this repository, beside the code a change may edit. A `code` change may not edit a guard or the other code that checks the factory's work, so the loop cannot loosen what judges it. A `pack` change may not edit a pack that judges that work, including readiness, the architecture reviews, `development.validate`, `improvement.*`, `quality.judge` and `security.review`. A `configuration` change may edit `application*.yml` only when every protected key stays as it is, including `factory.canary`, `factory.screen`, `factory.governance` and the model budgets. [CODEOWNERS](../.github/CODEOWNERS) names who must review the code that checks the factory's work, the settings files and the workflows. GitHub requires that review only when branch protection on trunk requires code-owner review, a setting this repository does not hold.

The allowlist is the same list draft is shown and review is checked against:

- A `pack` change is a `.md` file under that agent's pack directory, other than a pack that judges the factory's work.
- A `code` change is a `.java` file under `factory-core/src/main/java/`, other than a file whose name ends in `Guard.java` or one of the files and folders [GitHubChangePublisher](chapters/adapter/improvement/GitHubChangePublisher.md) names as checking the factory's work: the improvement adapter, screening, governance, the kill switch, the human gate, budgets and routing, the pass interceptors, readiness, secrets, configuration, assurance, the spec tools an agent is given and the sessions that serve them, the canary, the criterion and conflict readers, the golden cases, and the spec catalog reader.
- A `configuration` change is an `application` file ending in `.yml` under `factory-app/src/main/resources/` that leaves the protected keys unchanged.
- A path that contains `..`, starts with `/`, contains a backslash, or contains `//` is refused. So is a file over 50,000 characters. Workflow files and secrets match none of the three prefixes, so they are refused.

## What an accepted judgment is allowed to do

When review accepts and every path is on that list, [LocalChangeBranch](chapters/adapter/improvement/LocalChangeBranch.md) writes an `improve/<work>/<agent>` ref with git plumbing. It does not check out a branch, and it does not change the index or the working tree. [GitHubChangePublisher](chapters/adapter/improvement/GitHubChangePublisher.md) then talks to GitHub. It never merges. An open pull request for the same branch is linked, and a second one is not opened.

`factory.improvement.git.enabled` is false in the shipped [application.yml](../factory-app/src/main/resources/application.yml). The publisher then returns the note `No pull request can be completed on the remote because git publishing is off.` A missing `factory-github-token` returns the note that the token is missing. Either way the judgment stays stored, with the local ref and the diff when the files were allowlisted.

The factory run's tools do not open this pull request. They are not read-only, though: the factory writes the checkout's requirements catalog through the spec server, and a client's build runs in a hardened container unless the sandbox is the host. A high risk tier does not add an approval step around them.

## What you see

The Improvements page shows the agent, the verdict, the kind, the suggestion, the publish note, the branch, the diff, and the files. The run page shows the same judgment beside the conversation the worker read. A remote that was never going to receive the change shows the note above. `app.ai.run.status` has already counted the factory status. The improvement calls do not add a factory step.

## Exercise

Two judgments have been reviewed as accepted `code` changes. The first edits `factory-core/src/main/java/com/davidparry/factory/adapter/agent/PackAgent.java`. `factory.improvement.git.enabled` is false. The second edits `.github/workflows/ci.yml`.

Decide what is stored for each, and what must not happen to the repository.

### Answer

The first judgment keeps kind `code`. A local `improve/` ref is written, the working tree stays as it is, and the stored note says git publishing is off. There is no pull request URL, and nothing is merged.

The second path is outside the allowlist, so acceptance fails even though review said yes. Draft gets one more try. If that draft is still outside the list, the stored kind is `instruction`, the note is `review rejected the draft`, and the publisher is not called. `ci.yml` is not written, locally or on GitHub.
