# Waiting for a person

Two things make `REQ-1` wait:
- the readiness verdict asks questions;
- a pack's `human` rule asks a person to decide.

Both are Embabel waits. An action throws an awaitable, the process stops as `WAITING`, and the answer comes back through the awaitable's `onResponse`. This lesson covers those pieces, the sweep that ends a wait nobody answers, and what keeps a wait across a restart. When a pack asks a person, and what the page shows, are the pack's rules, which [Asking a person](asdlc-human-review.md) teaches. The shipped packs set none, so they only wait for answers.

## An action that cannot go on throws an awaitable

| Stage | What its action throws | The awaitable's payload |
| --- | --- | --- |
| `AwaitingAnswers` | `AwaitableResponseException(new QuestionsRequest(round, questions))` | the verdict's questions |
| `AwaitingPerson` | `AwaitableResponseException(new PersonRequest(request))` | the id of the request |

Embabel catches the exception and puts the awaitable on the blackboard. The process's status becomes `WAITING`, and the call that ran it returns. [RunStates](chapters/adapter/pass/RunStates.md) reads that as `waiting`, with reason `awaiting-answers` or the reason of the person's request.

[QuestionsRequest](chapters/adapter/pass/QuestionsRequest.md) and [PersonRequest](chapters/adapter/pass/PersonRequest.md) both extend Embabel's `AbstractAwaitable`, and their answers implement `AwaitableResponse`. A person's request also needs what a person sees. [HumanRequests](chapters/adapter/pass/HumanRequests.md) writes it beside the awaitable as a `HumanRequest`, holding the page, the outcomes, the inboxes and the expiry, together with the link's hash. Only the hash is stored. [HumanLinks](chapters/adapter/human/HumanLinks.md) indexes it in an Embabel context named `human-link-<sha256>`, so any node can find the run a link belongs to.

## The answer is the awaitable's response

Answers to the readiness questions come to `POST /api/runs/REQ-1/answers`. `EmbabelRuns.answer` takes the run's lock and calls `QuestionsRequest.onResponse`, which:
- hides the request;
- adds the answer as `PriorAnswer.person(text)`;
- hides the stages and adds `Screening(round + 1)`;
- returns `ResponseImpact.UPDATED`.

The process then runs on. An answer to a run that is not waiting on questions is kept for its next round.

A person's decision comes to `POST /api/hitl/request/answer`, with the link's GUID as a bearer token and an `Idempotency-Key`.
- [HumanDesk](chapters/adapter/pass/HumanDesk.md) takes the run's lock and puts the `HumanDecision` on the blackboard beside the request.
- It saves the process with `AgentProcessRepository.update` before the decision counts. A second answer then finds the request answered.
- When that save loses a race, the decision is hidden again and the answer is refused as `in-flight`.
- Once the decision is recorded, the run is resumed on another thread.

`EmbabelRuns.resume` runs a `WAITING` process only when its `PersonRequest` settles. `settle` finds the decision and calls `onResponse`, which hides the request and the stages, then:

- `reject` goes to `Failed("rejected")`;
- `approve` goes to `Screening(0, approved)`;
- `proceed` and `needs-info` go to `Screening(0, rerun)`.

The screen comes first because a decision's note is a person's text (lesson 3). The stage it carries says where the run goes after it.
- `approved` is the step after the one under review, for a review rule.
- `rerun` is the same step again. On a failure there is no step after, so `approve` runs the step again too.
- After `max-reruns` send-backs of one step, 2 by default, a rule that fires again escalates the run as `reruns-exhausted`.

## Embabel's wait has no deadline

An Embabel wait lasts until something answers it. [WaitSweeper](chapters/adapter/pass/WaitSweeper.md) runs every `factory.hitl.sweep-every`, 1 minute by default:
1. It lists the waiting runs from the snapshot index, which reads each snapshot's status code, and gets each of those processes from the platform.
2. It expires every request past its `expires`, 72 hours by default.
3. It resumes those runs. `settle` finds no decision and the expiry passed, so the run goes to `Escalated("decision-expired")`.

## A wait survives a restart

`embabel.agent.platform.persistence.checkpoint-policy: LIFECYCLE` has Embabel write the process to the board backend's `AgentProcessSnapshotStore` when it waits and when it finishes, never while it runs. [CheckedSnapshots](chapters/adapter/memory/CheckedSnapshots.md) wraps each backend's store. Each store writes a snapshot only at the version it expects, so two nodes cannot both write one run.

So any node can take the answer. `getAgentProcess` restores the process from its newest snapshot, blackboard and all, and the run goes on from where it waited. A restored process keeps only its budget's policies, which is why `PassLimits` checks the kill switch and the deadline again before each step (lesson 2). A run stopped by a restart before it ever waited has no snapshot, so its next start begins it again.

## What you see

`GET /api/runs/REQ-1` shows `waiting` with its reason. The notice with the link goes to the request's inboxes when the process waits (lesson 7). `GET /api/hitl/request` with the link's bearer token shows the request as the run has it now, and opening it never writes, because mail and chat scanners open links on their own. [The clarification loop](chapters/files/features/clarification-loop-feature.md) and [human review](chapters/files/features/human-review-feature.md) features specify both waits.

## Training

1. What does an action do when the run must wait, and what does Embabel do then?
2. Why does `HumanDesk` save the process before a decision counts?
3. What ends a wait nobody answers?

### Answers

1. It throws an `AwaitableResponseException` holding an awaitable: a `QuestionsRequest` or a `PersonRequest`. Embabel puts the awaitable on the blackboard, the process becomes `WAITING`, and the run returns until an answer's `onResponse` updates it.
2. So two answers to one request cannot both be recorded. Each store saves only at the version it expects, so the second save fails and is refused as `in-flight`, and the next answer finds the request answered.
3. `WaitSweeper`, every minute. It expires requests past their `expires` and resumes their runs, and `PersonRequest.settle` escalates each with `decision-expired`.

## Exercise

`REQ-1` is waiting on a person's review on node A, and node A restarts. Three hours later the person approves, through node B. Decide what happens, and why the run's 30-minute deadline does not stop it.

### Answer

When the run began waiting, Embabel wrote its snapshot, because the policy is `LIFECYCLE`. Then:
1. Node B's `HumanDesk` finds the request from the link's token hash through the `human-link-<sha256>` context.
2. `getAgentProcess` restores the process from its snapshot, with the request, the link and the stages on its blackboard.
3. The decision is recorded and saved at the version node B read, and the run is resumed.
4. `settle` approves, so the run goes to `Screening(0, next step)`. The screen reads the note first, then the next step runs.

The restored process kept only its budget's policies. `PassLimits` checks the deadline again before each step and takes the time spent waiting on a person's decision off it, so the 3 hours do not count. Time spent waiting for answers to readiness questions would have counted.
