# The agentic lifecycle

Two workflows run in this factory, and they do not share a thread. The factory pass judges requirements and, when they are ready, designs from them. The improvement pass reads a recording of that work after the factory pass has already stopped. A caller who posted requirements is answered with the factory status. The judgment of the recording arrives later, on its own.

```mermaid
flowchart TD
  intake[Intake HTTP or queue]
  screen[InputScreen]
  ready[readiness]
  wait[Wait for a person's answers]
  components[design.components]
  risks[design.risks]
  plan[design.task-plan]
  trace[traceability]
  replay[ReplayRecorder records the pass]
  worker[ImprovementWorker leases it]
  triage[improvement.triage]
  draft[improvement.draft]
  review[improvement.review]
  pr[GitHubChangePublisher optional PR]
  intake --> screen --> ready
  ready -->|needs clarification| wait --> ready
  ready -->|READY| components --> risks --> plan --> trace
  trace --> replay --> worker --> triage
  triage -->|pack code or configuration| draft --> review
  review -->|still rejected after one redraft| stored[Judgment stored not published]
  review -->|accepted and git.enabled| pr
```

Read the lessons in this order. Each one is a pass you can follow on a running factory, and each one ends with a decision.

1. [One factory pass](asdlc-factory-run.md) takes a requirement from intake to a status you can read back.
2. [The screen and the person accountable](asdlc-screen-and-governance.md) decide whether any agent is allowed to read the text.
3. [Judging readiness](asdlc-readiness.md) is the step that either waits for a person or hands the work to design.
4. [Designing from a ready verdict](asdlc-design.md) is the fixed sequence after `READY`.
5. [Asking a person](asdlc-human-review.md) is a rule in an agent's pack that holds the run at its step until a person decides.
6. [What the next pass is allowed to remember](asdlc-memory.md) is the run's blackboard, the contexts, and the propositions that survive a restart.
7. [Judging a stopped pass](asdlc-improvement.md) is triage, one draft, one review, and a pull request that stays off until you turn it on.
8. [Operating the pass](asdlc-operate.md) is where you look, and which settings change the outcome of the lessons above.

[The Embabel course](embabel.md) teaches the framework under these lessons: each Embabel and DICE piece the pass runs on, and how the factory uses it.

The chapters under [chapters](chapters/README.md) are the reference for every type and file. They restate each source comment. These lessons are the path through those types. When a lesson and a chapter disagree, the chapter was generated from the source, and the source wins: fix the lesson.

## A pass returns before it is judged

`POST /api/runs` runs the factory pass on the caller's thread and returns the status. [ReplayRecorder](chapters/adapter/improvement/ReplayRecorder.md) records that pass from the events Embabel publishes for it: a row opens on the pass's first turn, and when the run waits or ends the row is left pending and the worker is woken. The HTTP call does not stay open for triage, draft, or review. Those model calls run in the improvement agent's own Embabel process, not the run's, and nothing they do is written onto the run's blackboard.

A pass that recorded nothing, such as a second request for a run that was already finished, is discarded. A screen refusal is a recorded decision, so the worker still receives it.

## Exercise

You post requirements for `REQ-1`. The response says `waiting`. The Improvements page is still empty.

Decide what you are waiting for, and what you must not do with the HTTP call.

### Answer

You are waiting for a person to answer the readiness questions. The factory pass has finished. Improvement may still lease that pass, and an empty Improvements page means the worker has not stored a judgment yet. You read the judgment later. You do not hold the HTTP call open, and you do not start design. A person's answer resumes the run, and design starts only when the next readiness round stores `READY` with a cited acceptance criterion.
