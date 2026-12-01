# What the next pass is allowed to remember

`REQ-1` completed for `product:billing`. A second requirement, `REQ-2`, names the same context. You need to know which answers the judge will see, which memory is allowed to be cut, and which of it is still there after a restart.

## The board the step reads

[MemoryId](chapters/domain/memory/MemoryId.md) names the slices. `requirements` is the text intake appended. `prior-qa` is a person's answers. `decisions` is what readiness wrote. `attempts` is one entry per attempt, written by the runtime. `run-status` is the newest status. `governance` is the owner and the tier, written once.

[ContextPlanner](chapters/domain/agent/ContextPlanner.md) fills the model window in a fixed order. Required entries go in first. If they do not fit, the step fails with `context-budget` and the model is not called. Readiness marks `requirements` required, so a verdict on part of the requirements is refused rather than silently cut. Preferred and optional entries may be cut, and the cut is named. `memory-selector` runs when the planner asks it to choose among those entries. It is not a step of the design sequence. [Context budget](chapters/files/features/context-budget-feature.md) is the specification.

On completion, `prior-qa` is copied into the run's contexts. Decisions are left out, so a verdict on `REQ-1` is not read as the latest decision on `REQ-2`. The next run that names `product:billing` starts with the answers people already gave. A run that names another product does not. [Memory contexts](chapters/files/features/memory-context-feature.md) is the specification. When `prior-qa` on a new board grows past the compact threshold, it is summarized and the underlying entries stay.

## Long-term propositions

A completed run proposes what it learned. Gates reject, reinforce, supersede, or contradict. An answer people gave is pinned and does not fade. A verdict fades, and one whose confidence falls below the floor is marked stale. Nothing is deleted. Three active level-0 propositions of one type become one level-1 summary, with no model call. Search returns the propositions whose words match, most matches first.

## What a restart keeps

The memory backend and the improvement backend are chosen separately.

| Profiles | Board, contexts, locks | Long-term memory | Improvement replay |
| --- | --- | --- | --- |
| `local` | This process | This process | This process |
| `jdbc` | Postgres | Postgres | Postgres |
| `redis` added to another profile | Redis | Wherever `factory.memory.backend` puts it | Unchanged |
| `obsidian` | Unchanged | The vault | Unchanged |

`local,jdbc,redis` keeps the board, contexts, and locks in Redis, and the long-term propositions and the improvement replay in Postgres. `local,redis,obsidian` keeps the propositions in the vault and the replay in the process. A restart of that second combination drops the replay. [Running each configuration](running-configurations.md) is the command for each row. Dropping the compose volumes deletes the boards, the propositions, and the replays that lived on those volumes.

## What you see

`GET /api/admin/contexts/product:billing` returns the entries a later run will draw. The run page lists the slices on this board and the tokens spent. After a restart, `/actuator/info` reports the backend of each component, including `improvement`.

## Exercise

The process was started with `--spring.profiles.active=local,redis,obsidian`. It has a completed `REQ-1`, a proposition in the vault, and a stored improvement judgment. You stop the process and start it again with the same profiles. Redis and the vault are still up.

Decide what `REQ-2` can see, and what the Improvements page can still show.

### Answer

`REQ-2` can see the board, the contexts, and the locks in Redis, and the long-term notes in the vault, once its own pass starts and names `product:billing`. The improvement judgment was in the process. The Improvements page does not show it after the restart. Add the `jdbc` profile, and keep the vault for long-term memory, when that judgment has to survive. The vault does not store the replay.
