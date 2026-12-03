# What the next pass is allowed to remember

`REQ-1` completed for `product:billing`. A second requirement, `REQ-2`, names the same context. You need to know which answers the judge will see, what reaches a step's prompt, and which of it is still there after a restart.

## The blackboard the step reads

Each run is an Embabel process, and its blackboard holds what the run knows: the requirements, its start and its [RunGovernance](chapters/domain/run/RunGovernance.md), each answer a person gave, each try as a [StepAttempt](chapters/domain/agent/StepAttempt.md), each step's output, and each request for a person with its decision.

A step's prompt is not filled from the whole blackboard. Its pack's Jinja template names what it reads, such as the requirements, the answers, the component draft, or the note of the person who sent the step back. A pack that lists the `board` tool lets the model fetch the newest object of one kind that the prompt left out. Nothing is compacted or cut to fit: a prompt larger than the model's window fails the step with `context-budget` before the call. [Context budget](chapters/files/features/context-budget-feature.md) is the specification.

## Memory contexts

On completion, [ContextPromotion](chapters/adapter/pass/ContextPromotion.md) copies the answers people gave into each memory context the run read, and an answer the context already holds is not copied twice. Verdicts are left out, so a verdict on `REQ-1` is not read as the latest decision on `REQ-2`. The next run that names `product:billing` starts with the answers people already gave, copied onto its blackboard as a person's answers, so the screen reads them again. A run that names another product does not. [Memory contexts](chapters/files/features/memory-context-feature.md) is the specification.

## Long-term propositions

A completed run also leaves what it learned in each context it ran on, as DICE propositions. [LongTermLearning](chapters/adapter/longterm/LongTermLearning.md) offers each answer a person gave as a pinned proposition with full confidence, and the newest readiness verdict as one that fades. DICE revises what is offered against what the context already holds: a proposition that repeats an earlier one reinforces it, one that refines it is merged with it, and one that contradicts it lowers its confidence. DICE's dream loop then consolidates the context once enough has changed in it.

A step reads long-term memory as its pack's `long-term` block asks. The most important propositions above the block's confidence and importance floors go in the prompt up front. With `search-tool: true`, the model also gets DICE's memory tool, which searches the rest by meaning and by words. Propositions are embedded with `all-MiniLM-L6-v2`, which Embabel's ONNX starter runs inside the JVM. Without an embedding model, search matches words only.

## What a restart keeps

The memory backend and the improvement backend are chosen separately. Embabel saves a run's snapshot to the board backend when the run waits and when it ends, never while it runs.

| Profiles | Run snapshots and contexts | Long-term memory | Improvement replay |
| --- | --- | --- | --- |
| `local` | This process | This process | This process |
| `jdbc` | Postgres | Postgres | Postgres |
| `redis` added to another profile | Redis | Wherever `factory.memory.backend` puts it | Unchanged |
| `obsidian` | Unchanged | The vault | Unchanged |

`local,jdbc,redis` keeps the run snapshots and the contexts in Redis, and the long-term propositions and the improvement replay in Postgres. `local,redis,obsidian` keeps the propositions in the vault and the replay in the process. A restart of that second combination drops the replay. [Running each configuration](running-configurations.md) is the command for each row. Dropping the compose volumes deletes the snapshots, the contexts, the propositions, and the replays that lived on those volumes.

## What you see

`GET /api/admin/contexts/product:billing` returns the entries a later run will draw, and the context's propositions by level. The run page lists the objects on the run's blackboard and the tokens spent. After a restart, `/actuator/info` reports the backend of each component, including `improvement`.

## Exercise

The process was started with `--spring.profiles.active=local,redis,obsidian`. It has a completed `REQ-1`, a proposition in the vault, and a stored improvement judgment. You stop the process and start it again with the same profiles. Redis and the vault are still up.

Decide what `REQ-2` can see, and what the Improvements page can still show.

### Answer

`REQ-2` can see the answers in the `product:billing` context in Redis, and the long-term notes in the vault, once its own pass starts and names `product:billing`. `REQ-1`'s snapshot is still in Redis, so `GET /api/runs/REQ-1` still answers `completed`. The improvement judgment was in the process. The Improvements page does not show it after the restart. Add the `jdbc` profile, and keep the vault for long-term memory, when that judgment has to survive. The vault does not store the replay.
