# A second agent judges the pass

When `REQ-1`'s pass stops, a second Embabel agent, `factory-improvement`, reads what happened and may propose one change to the agent that failed. It runs on the same platform, with the same prompt runners and roles as the pass, but as its own process, off the run's thread. This lesson covers how it is invoked, its one action, and the Embabel loop that drafts and reviews a change. What happens to an accepted change, its branch and its pull request, is in [Judging a stopped pass](asdlc-improvement.md).

## From a pass to an improvement case

1. While the pass runs, [ReplayRecorder](chapters/adapter/improvement/ReplayRecorder.md) records its turns: each model reply, tool call and screen decision (lesson 7).
2. When the run waits, pauses or ends, it closes the pass with the run's status and a metrics turn, and wakes the worker. A pass that recorded nothing is discarded.
3. [ImprovementWorker](chapters/adapter/improvement/ImprovementWorker.md) leases the pending pass on a daemon thread of its own. A crash leaves the lease to run out, so another worker picks the pass up.
4. [AgentImprovementWorkflow](chapters/adapter/improvement/AgentImprovementWorkflow.md) turns the replay into an `ImprovementCase` and calls `AgentInvocation.create(platform, Decision.class).invoke(case)`.

`AgentInvocation` names no agent. It asks for a `Decision`, and Embabel takes the deployed agent with a goal whose output is one, `factory-improvement`, and runs it on the case. Its process is not a `factory-pass` one, so `ReplayRecorder` does not record it, and judging a pass never queues another.

## One action, three packs

[ImprovementAgent](chapters/adapter/improvement/ImprovementAgent.md) is an `@Agent` with one action, `judge`, which is also its `@AchievesGoal`. It takes the case, an `ActionContext`, and the `@Provided` `ImprovementSteps` and `AgentPacks`. Each of its three steps asks its pack's runner, in the same way a pass step does (lesson 4):

```java
packs.pack(agent).runner(context).rendering(agent.value()).createObject(type, Map.of("message", message))
```

The three packs, `improvement.triage`, `improvement.draft` and `improvement.review`, run on the `decision` role. They get no long-term memory, no tools and no person's review: those are added by `PassSteps`, which the improvement agent does not use.

[ImprovementSteps](chapters/adapter/improvement/ImprovementSteps.md) does the judging:

1. Triage reads the replay and names the agent that failed. It gives a verdict, `met`, `partial` or `missed`, a kind of change and a suggestion. A triage that fails, or names no factory agent, keeps a `missed` judgment without a draft.
2. Only a `pack`, `code` or `configuration` change is drafted. An `instruction` or `none` is kept as the judgment's suggestion, for a person.
3. A publishable change goes to the draft and review loop.

## The draft loop is RepeatUntilAcceptable

```java
RepeatUntilAcceptableBuilder.returning(Draft.class)
        .consuming(ImprovementCase.class)
        .withFeedbackClass(Checked.class)
        .withMaxIterations(2)
        .withScoreThreshold(1.0)
        .repeating(attempt -> ...)            // draft, given the last rejection
        .withEvaluator(evaluation -> ...)     // review, and the path allowlist
        .asSubProcess(context)
```

Embabel's `RepeatUntilAcceptable` runs the loop as a subprocess of `judge`:
- Each try drafts a change with `improvement.draft`, given the last rejection and the agent's five most recent judgments.
- The evaluator checks it with `improvement.review` and the allowlist of paths a change may touch. A `pack` change may touch only the agent's own templates, a `code` change only Java under `factory-core/src/main/java/`, and a `configuration` change only an `application` YAML file under `factory-app/src/main/resources/`.
- The feedback is a `Checked`, an Embabel `Feedback` whose score is 1.0 when accepted and 0 otherwise, so the threshold of 1.0 means only an accepted draft ends the loop early.
- After 2 drafts, Embabel hands back the best one, from the loop's `AttemptHistory`.

Embabel's planner may pick the repeating step once more after the loop has finished. That step then hands back the best draft without asking the model again.

An accepted draft becomes a `Decision` with its edits to publish. A rejected one becomes an `instruction` judgment, with the review's suggestion, for a person.

## REQ-1, after three failed design tries

1. `REQ-1` is escalated with `consecutive-failures`, because `design.components` cited a requirement the run did not hold three times. `ReplayRecorder` closes the pass with the replay of each try.
2. The worker leases it, and `AgentInvocation` runs `factory-improvement` on it.
3. Triage names `design.components`, `missed`, `pack`, with the suggestion to cite only the ids the requirements list.
4. The first draft edits `prompts/design.components.jinja`, the agent's own template, so the allowlist passes it. Review accepts it, so its `Checked` scores 1.0 and the loop ends.
5. The `Decision` carries the edit to publish. The worker commits it to a local `improve/` branch without checking it out, and stores the diff for the admin console.

## What you see

`GET /api/admin/improvements` lists each judged pass with its verdict, its kind of change, its suggestion, and its local branch, diff and pull request. `GET /api/admin/runs/{id}` shows a pass's turns and its judgment. Nothing is merged.

## Training

1. How does `AgentImprovementWorkflow` start the improvement agent without naming it?
2. What does a `Checked` score, and why is the threshold 1.0?
3. Why do the improvement agent's model calls never become a pass to judge?

### Answers

1. `AgentInvocation.create(platform, Decision.class).invoke(case)` asks for a `Decision`. Embabel takes `factory-improvement`, the deployed agent with a goal whose output is one, and runs it on the `ImprovementCase`.
2. 1.0 when review and the path allowlist accept the draft, and 0 otherwise. Only an accepted draft is good enough to stop the loop before its two drafts are used.
3. `ReplayRecorder` records only `factory-pass` processes, and the improvement agent's process is `factory-improvement`.

## Exercise

Review rejects both drafts for `REQ-1`'s change. Decide what the improvement agent returns, and what the worker does with it.

### Answer

`RepeatUntilAcceptable` stops after its 2 drafts and hands back the best so far. Its `Checked` is not accepted, so `ImprovementSteps` returns a `Decision` whose judgment is an `instruction`, carrying the review's suggestion and the best draft's edits, with nothing to publish. An `instruction` is not publishable, so the worker opens no branch and no pull request. It saves the judgment, and a person reads the suggestion on the admin console.
