# Testing code that runs on Embabel

Embabel runs the pass, so a test of the pass needs Embabel too. The factory tests at four depths, and only tests chosen on purpose call a real model:

1. domain rules, on plain objects, with no Embabel at all;
2. one action, on Embabel's `FakeOperationContext`;
3. the whole pass, on the real Embabel platform with every provider's model scripted;
4. each backend's stores, against the contract every backend must meet.

On top of the tests, two rules keep Embabel where it belongs, and the book's generator checks that every Embabel import is explained.

## The domain needs no Embabel

[ArchitectureTest](../factory-core/src/test/java/com/davidparry/factory/arch/ArchitectureTest.java) holds two rules over `factory-core`'s classes:
- `domainIsFreeOfEmbabel`: no class in a domain package depends on `com.embabel`. So a domain rule, such as a pack's `human` block or a reason code, is tested on plain records.
- `embabelIsReachedOnlyFromAdaptersWiringAndMeters`: outside the adapter, configuration and observability packages, nothing depends on Embabel. The adapters implement Embabel's and DICE's SPIs, the configuration wires them, and the meters listen to Embabel's events.

The admin API in `factory-app` reads Embabel and DICE types too, and no rule covers that module.

## One action on a fake context

[ScreeningActionTest](../factory-core/src/test/java/com/davidparry/factory/adapter/pass/ScreeningActionTest.java) tests the screening action without a process. Embabel's `FakeOperationContext` gives an action an `OperationContext` with a blackboard and the decision services the test hands it:

```java
FakeOperationContext context = FakeOperationContext.withDecisionServices(phrases());
// the requirements and a person's answer go on context's blackboard
Stage next = this.steps.screen(new Stage.Screening(1), context);
assertThat(next).isInstanceOfSatisfying(Stage.Escalated.class,
        escalated -> assertThat(escalated.reason()).isEqualTo(ReasonCode.PROMPT_INJECTION.code()));
```

Its other cases are:
- clean texts in round 2 go on to `Judging(2)`;
- with `DecisionServiceRegistry.empty()`, a context with no screen service, the text is refused as `screen-unavailable` rather than let through.

No planner runs, and no model is asked.

## The whole pass on scripted models

[ScriptedChatModel](../factory-core/src/test/java/com/davidparry/factory/testsupport/ScriptedChatModel.java) is a chat model that replays a queued script instead of calling a provider. Each call pops the next turn: text, tool calls, a thrown error, or a delay. It records every prompt it was sent, so a test can assert what the factory actually sent.

[ScriptedModels](../factory-core/src/test/java/com/davidparry/factory/testsupport/ScriptedModels.java) puts one behind every provider, from the scripts `anthropicScript`, `openAiScript`, `ollamaScript` and `modelJarsScript`. Each provider's own checks and options still apply, and only the calls are scripted.

So the real Embabel platform runs:
- the planner picks the actions, and the stages move on the blackboard;
- `createObject` binds and validates the scripted JSON;
- a scripted 503 goes through `StepFailures`, the cooldown in `ModelEvents` and Embabel's action retry;
- a scripted tool call goes through Embabel's tool loop and `CountedTool`;
- an awaitable makes the process wait.

The Cucumber features drive the same platform. [WorkflowSteps](../factory-app/src/test/java/com/davidparry/factory/cucumber/WorkflowSteps.java) starts and answers runs through `Runs` on scripted models, and reads back their blackboards and the meters each scenario moved. The judge and the local design fallback answer from the Ollama script, and Claude from the Anthropic one. So a scenario scripts each step it expects, in the order the run calls them.

## Each backend meets one contract

The `factory-test-contracts` module holds what every backend's stores must do:

- [SnapshotStoreContract](chapters/contract/SnapshotStoreContract.md), for Embabel process snapshots: keep each process's newest snapshot, write one only at the version expected, find a parent's children, and list the processes that are waiting.
- [ContextRepositoryContract](chapters/contract/ContextRepositoryContract.md), for Embabel contexts: keep a context's objects in order with their types, and save a factory context only at the version it was read at.
- [PropositionRepositoryContract](chapters/contract/PropositionRepositoryContract.md), for DICE propositions: keep a proposition whole and find it by its context, mentions, status, grounding and level, and answer DICE's queries. With an embedding model it finds propositions by meaning, and without one by their words.

Each backend's test extends the class and supplies a store on a reachable backend. So the in-memory, Postgres, Redis, MongoDB, DynamoDB and Cosmos DB stores, and the Obsidian vault for propositions, are held to the same behaviour that Embabel and DICE rely on.

## The book checks every Embabel import

[The generator of this book](chapters/files/build/Chapters.md) explains each library a type imports, and Embabel and DICE piece by piece. An Embabel import that no piece's entry covers falls to the `com.embabel.` catch-all, which has no explanation, and the generator stops:

```
<Type> imports com.embabel..., which no library entry covers; add one to LIBRARIES in factory-app/src/docs/Chapters.java
```

So a new Embabel piece cannot reach the code without its explanation, and without the training question its chapters ask about it.

## Real models, on purpose

[ReviewModelJarsIT](chapters/files/suites/ReviewModelJarsIT.md) and [ReviewOllamaIT](chapters/files/suites/ReviewOllamaIT.md) hold the judge to three golden cases, because a judge that answers differently is worse than one that waits for its retry. They run under `mvn verify -Pmodeljars` and `mvn verify -Pollama`. [DesignAnthropicIT](chapters/files/suites/DesignAnthropicIT.md) runs the design model on Anthropic's API and spends real tokens, so it runs only under `mvn verify -Panthropic`.

## What you see

`mvn verify` runs the domain, action, pass and contract tests, and the Cucumber scenarios of each feature, such as [readiness](chapters/files/features/readiness-feature.md). [The test report](test-report.md) records each run, with its counts and coverage.

## Training

1. Why can the domain be tested on plain objects?
2. What does `FakeOperationContext` give an action test, and what does it leave out?
3. What does a scripted pass test exercise that an action test does not?

### Answers

1. `domainIsFreeOfEmbabel` keeps every domain package free of Embabel, so a domain rule never needs an agent platform.
2. It gives an `OperationContext` with a blackboard and the decision services the test chooses. It leaves out the process, the planner and the models.
3. Embabel itself: the planner choosing actions, binding and validating replies, the action retry, the tool loop, and waits. Each one runs for real, with only the model calls scripted.

## Exercise

Lesson 4 followed `design.components` on `REQ-1` while Claude was unavailable. Its first try got a 503, and the fallback's first draft cited `REQ-9`. Decide which scripts get the replies to `design.components`, in what order, and what the test can then assert.

### Answer

The Anthropic script gets one turn: a thrown 503, for the first try. `ModelEvents` puts Claude on cooldown, so the retry goes to the Ollama fallback. After the readiness verdict, the Ollama script holds two drafts in a row:
- the one citing `REQ-9`;
- the corrected one, for the second call Embabel's validation makes within the same try.

The later steps' replies follow.

The test can then assert:
- two `StepAttempt`s on the blackboard: try 1 failed on Claude as `provider-unavailable`, and try 2 succeeded on the Ollama model;
- from the prompts the Ollama script recorded, that its second call carried the violation;
- that the run went on to `design.risks`.
