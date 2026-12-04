# Judging a stopped pass

`REQ-1` has stopped. The caller already has the factory status. On another thread, a worker leases the recording and decides whether any file should change. Follow that judgment until it is stored, including the two outcomes that leave it stored and unpublished.

## The recording is not the judgment

[ReplayRecorder](chapters/adapter/improvement/ReplayRecorder.md) records each pass of a factory run from the events Embabel publishes for it. A row opens on the pass's first turn: each model reply, tool call, and screen decision is a turn. The row is left pending when the run waits, pauses, or ends. Prompt text goes to the store, never the log. Only `factory-pass` processes are recorded, so the improvement agent's own calls are not appended, and they cannot queue another pass. A pass with no turns is discarded. A wake-up that fails still leaves the row pending. The worker polls once a second, so a lost wake is not a lost judgment.

[ImprovementWorker](chapters/adapter/improvement/ImprovementWorker.md) holds a pending pass for five minutes. A crash leaves the row to be leased again once that lease ends. Rows older than `factory.improvement.retention-days` (90) are swept. The worker runs while `factory.improvement.enabled` is true.

## Triage, one draft, one review

[AgentImprovementWorkflow](chapters/adapter/improvement/AgentImprovementWorkflow.md) runs the [ImprovementAgent](chapters/adapter/improvement/ImprovementAgent.md), an Embabel agent, on the leased replay, on the worker's thread. Each of its steps runs on its pack's role, the decision model unless `factory.models.agents` sets another for that agent, with its `prompts/<id>.jinja` template and a typed reply.

1. Triage names the factory agent that failed, a verdict of `met`, `partial`, or `missed`, and a [change kind](chapters/domain/improvement/ChangeKind.md). It may not name `improvement.triage`, `improvement.draft`, or `improvement.review`. A reply that names no agent is stored as `missed` and `instruction`.
2. `instruction` and `none` are stored for a person. Draft and review do not run, and the publisher is not called.
3. `pack`, `code`, and `configuration` are publishable. Draft writes the files. Review accepts or rejects them. A rejection, or a path that fails the allowlist, is drafted once more with the rejection and reviewed once more: Embabel's `RepeatUntilAcceptable` loop, with at most two drafts.
4. Still rejected after that redraft: the stored kind becomes `instruction`, the note is `review rejected the draft`, and the publisher is not called.

The allowlist is the same list draft is shown and review is checked against:

- A `pack` change is that agent's prompt template, `factory-core/src/main/resources/prompts/<agent>.jinja`, or its system template, `factory-core/src/main/resources/prompts/<agent>.system.jinja`. Its `agent.md` is not on the list.
- A `code` change is a `.java` file under `factory-core/src/main/java/`.
- A `configuration` change is an `application` file ending in `.yml` under `factory-app/src/main/resources/`.
- A path that contains `..`, starts with `/`, contains a backslash, or contains `//` is refused. So is a file over 20,000 characters. Workflow files and secrets match none of the three prefixes, so they are refused.

## What an accepted judgment is allowed to do

When review accepts and every path is on that list, [LocalChangeBranch](chapters/adapter/improvement/LocalChangeBranch.md) writes an `improve/<work>/<agent>` ref with git plumbing. It does not check out a branch, and it does not change the index or the working tree. [GitHubChangePublisher](chapters/adapter/improvement/GitHubChangePublisher.md) then talks to GitHub. It never merges. An open pull request for the same branch is linked, and a second one is not opened.

`factory.improvement.git.enabled` is false in the shipped [application.yml](../factory-app/src/main/resources/application.yml). The publisher then returns the note `No pull request can be completed on the remote because git publishing is off.` A missing `factory-github-token` returns the note that the token is missing. Either way the judgment stays stored, with the local ref and the diff when the files were allowlisted.

The factory run's tools stay the `board` tool and DICE's memory search, and both only read. They do not open this pull request. A high risk tier does not add an approval step around them.

## What you see

The Improvements page shows the agent, the verdict, the kind, the suggestion, the publish note, the branch, the diff, and the files. The run page shows the same judgment beside the conversation the worker read. A remote that was never going to receive the change shows the note above. `app.ai.run.status` has already counted the factory status. The improvement calls do not add a factory step.

## Exercise

Two judgments have been reviewed as accepted `code` changes. The first edits `factory-core/src/main/java/com/davidparry/factory/adapter/pass/PassSteps.java`. `factory.improvement.git.enabled` is false. The second edits `.github/workflows/ci.yml`.

Decide what is stored for each, and what must not happen to the repository.

### Answer

The first judgment keeps kind `code`. A local `improve/` ref is written, the working tree stays as it is, and the stored note says git publishing is off. There is no pull request URL, and nothing is merged.

The second path is outside the allowlist, so acceptance fails even though review said yes. Draft gets one more try. If that draft is still outside the list, the stored kind is `instruction`, the note is `review rejected the draft`, and the publisher is not called. `ci.yml` is not written, locally or on GitHub.
