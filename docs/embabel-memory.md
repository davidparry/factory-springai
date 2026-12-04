# What outlives a run

A run's blackboard ends with the run. Two pieces carry what it learned to the next run on the same product:
- Embabel contexts hold objects that a new run starts with on its blackboard.
- DICE keeps propositions, which a step reads back through its `Memory`.

This lesson follows a person's answer from `REQ-1` to `REQ-2`.

## A context is objects a run starts with

A run names its contexts when it starts, such as `"contexts": ["shop"]`, and its `RunStart` records them.
- The first is the process's own, through `ProcessOptions.withContextId("shop")`. Embabel puts that context's objects on the blackboard when it makes the process.
- Each further context copies its objects in with `Context.populate`.

The contexts are kept in the context backend's `ContextRepository`, set by `factory.memory.context.backend`. [FactoryContext](chapters/adapter/memory/FactoryContext.md) is the factory's Embabel `Context`, with a version. A backend saves it only while the stored version is still the one it read. [ContextUpdates](chapters/adapter/memory/ContextUpdates.md) reads a context again when another writer saved it first, so every writer's objects end up in it. Contexts hold more than answers: lesson 6's link index, `human-link-<sha256>`, is one too.

## A completed run promotes people's answers

When a run completes with its design done, [ContextPromotion](chapters/adapter/pass/ContextPromotion.md) copies each answer a person gave it into every context it read (lesson 7). Each copy is a `PriorAnswer` whose source is `context:shop`, and an answer the context holds already is not copied twice.

The next run on `shop` starts with those answers on its blackboard. The screen reads each of them again (lesson 3), because the run that filled the context may have had a weaker screen. Readiness and the design steps then read them among their `answers`.

## DICE keeps propositions

[LongTermLearning](chapters/adapter/longterm/LongTermLearning.md) is the last thing a completion does. Two proposers offer DICE propositions in each context the run ran on:

- [AnswerProposer](chapters/adapter/longterm/AnswerProposer.md) turns each answer a person gave into a pinned proposition with full confidence and importance 0.8, `factory.memory.long-term.answer-importance`. It is written `Q: ... A: ...` and mentions the question it answers.
- [DecisionProposer](chapters/adapter/longterm/DecisionProposer.md) turns the run's newest readiness verdict into a proposition of importance 0.5 that fades. Its confidence falls by \(e^{-2 \cdot 0.05 \cdot \text{days}}\), so it halves in about a week. It mentions the work it judged.

DICE's `LlmPropositionReviser` revises what was offered against what the context already holds, on the model role `dice-revision`, which the factory maps to its decision role:
- a proposition that repeats an earlier one reinforces it;
- one that refines it is merged with it;
- one that contradicts it lowers its confidence.

What revision returns is saved in the long-term backend's `PropositionRepository`. When revision fails, the propositions are saved as they were offered.

After 10 new active propositions in a context, `consolidate-after`, [DreamLoop](chapters/adapter/longterm/DreamLoop.md) runs DICE's dream loop over it:
- it abstracts propositions into summaries;
- it resolves contradictions;
- its decay sweep marks stale every unpinned proposition whose confidence has faded below 0.2.

Nothing is deleted, and a pass that fails does not stop the others.

## A step reads propositions through DICE's Memory

A pack's `long-term` block says what its step reads. [LongTermStepMemory](chapters/adapter/longterm/LongTermStepMemory.md) builds a DICE `Memory` from it: `Memory.forContext` over the run's first context and the backend's repository, with the block's topic and least confidence, its least importance when the block sets one, and an eager query of its `eager` most important propositions.

| Pack | Topic | Reads | How |
| --- | --- | --- | --- |
| `readiness` | answers and conventions for this product's requirements | the 5 most important propositions of at least 0.6 importance and 0.5 confidence | listed in the prompt, with `withPromptContributor` |
| `design-components` | what earlier requirements for this product settled | the 5 most important of at least 0.5 confidence | listed in the prompt, and DICE's memory tool, with `withReference` |

So readiness reads people's answers, proposed at 0.8, but not verdicts, proposed at 0.5. The memory tool lets the design model search the rest by meaning and by words, at most 5 propositions a search (`search-limit`). A pack without the block, or a run on no context, reads nothing from DICE.

Meaning comes from Embabel's default embedding model, `all-MiniLM-L6-v2`. Embabel's ONNX module runs it inside the JVM, after downloading it once into `~/.embabel/models`, about 90 MB. With it turned off, propositions are found by their words.

## REQ-1 to REQ-2

1. `REQ-1` runs on `shop`. Readiness asks which currencies are taken, and a person answers "Payments are taken in EUR only."
2. `REQ-1` completes with its design done. `ContextPromotion` copies the answer into `shop`. `LongTermLearning` offers it as a pinned proposition at 0.8, and the verdict as a fading one at 0.5. DICE revises them against `shop` and saves them.
3. `REQ-2` starts on `shop`. Embabel puts `PriorAnswer("Payments are taken in EUR only.", "context:shop")` on its blackboard. The screen passes it, and readiness's `answers` holds it.
4. Readiness's prompt also lists the answer's proposition from DICE. `design.components` can call the memory tool to search `shop` for "currency".

## What you see

`GET /api/runs/REQ-2` lists the run's contexts. `GET /api/admin/contexts/shop` shows the context's objects, its long-term propositions and the runs that drew on it. `GET /api/admin/works/REQ-2` shows the run's blackboard beside its contexts and propositions. The [memory context](chapters/files/features/memory-context-feature.md) feature specifies both.

## Training

1. Which pieces bring a context's objects onto a new run's blackboard?
2. Why is an answer that came from a context screened again?
3. Why does readiness's long-term memory hold people's answers but not earlier verdicts?

### Answers

1. Embabel, for the first context, which is the process's own through `ProcessOptions.withContextId`. `Context.populate`, called by `EmbabelRuns`, for each context after the first.
2. The context may have been filled by a run whose screen was weaker, and the text is a person's either way.
3. The readiness pack reads only propositions of at least 0.6 importance. Answers are proposed at 0.8 and verdicts at 0.5.

## Exercise

On `shop`, a person answered "EUR only" on `REQ-1`, and a month later "EUR and GBP" on `REQ-5`. Decide what `REQ-6`'s readiness reads about currencies, from the context and from DICE.

### Answer

The context copies and never revises. `ContextPromotion` added each answer `shop` did not hold, so `REQ-6` starts with both `PriorAnswer`s, and its `answers` lists both.

DICE revises. `AnswerProposer` offered `REQ-5`'s answer mentioning the same question, and revision weighed it against `REQ-1`'s. A contradiction lowers the earlier proposition's confidence. Once that is below the readiness pack's least confidence, 0.5, readiness's prompt lists only "EUR and GBP". How far it falls is the reviser's judgement, so readiness may still list both. The newer answer is in its `answers` either way.
