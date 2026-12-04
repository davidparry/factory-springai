# What a step may call

While `design.components` drafts `REQ-1`'s components, the model may want something its prompt left out, such as the newest readiness verdict. The `design-components` pack lists one tool, `board`, and every step also gets the MCP tools the factory's MCP clients found. This lesson covers:
- how a tool is declared;
- how it knows which run is asking;
- how every call is counted and capped;
- what an MCP server is allowed to see.

## A tool is a method

[BoardTools](chapters/adapter/tools/BoardTools.md) declares `boardLast` with Embabel's `@LlmTool` annotation. The model sees its description and one parameter, `kind`, marked `@LlmTool.Param`: `requirements`, `components`, `risks`, `task-plan` or `decisions`. The method also takes a `ToolCallContext`, which Embabel fills from the call's tool-call context and never from the model. The tool returns the newest object of that kind on the run's blackboard. A hidden object stays hidden.

## The tool-call context names the run

Two tool-call contexts are in play:
- The process's own, from its `ProcessOptions`, holds `work: REQ-1`, which names the process (lesson 2).
- Each step's runner gets two more keys from [FactoryTools](chapters/adapter/tools/FactoryTools.md), through `withToolCallContext`: `factory.work`, the process id, and `factory.agent`, the pack's id.

`boardLast` reads `factory.work` and asks the `AgentPlatform` for that process. So a tool call always reads the run that made it, and the model cannot name another run, because the work id is not one of its arguments.

## Every call is counted and capped

`FactoryTools` gives a step the tools its pack lists, then every MCP tool. It wraps each one in a [CountedTool](chapters/adapter/tools/CountedTool.md), an Embabel `DelegatingTool`, which does three things:
- It counts each call under the pack's tool id, so `boardLast` counts as `board`.
- It fails the try as `tool-limit` on the sixth call to one tool in one try. The cap is `factory.context.max-calls-per-tool`, 5.
- It cuts a result to about 1,000 tokens, `factory.context.tool-result-max-tokens`, so one large result cannot push the rest of the conversation out of the model's window.

A pack's `tool-minimums` names the calls a reply needs before it is trusted, and a reply that made fewer fails as `tool-minimum`. Embabel's own tool loop stops one model call after 20 tool calls in all, `embabel.agent.platform.toolloop.max-iterations`, with a `MaxIterationsExceededException`, which is also `tool-limit`.

Embabel hands an exception a tool throws back to the model as the tool's reply, so the model can try something else. A `ToolControlFlowSignal` is the exception that is not handed back: Embabel's tool loop lets it through. The factory's [StepFailedException](chapters/adapter/pass/StepFailedException.md) is one, for a tool past its cap or an MCP call without its agent. It ends the model call, and `PassSteps` fails the try with the failure it carries. `PassSteps` passes any other control-flow signal on to Embabel.

## What an MCP server sees

Spring AI's MCP client finds a server's tools, and Embabel's `SpringToolCallbackWrapper` turns each one into an Embabel `Tool`.
- [GuardedMcpTool](chapters/adapter/tools/GuardedMcpTool.md) wraps each, and refuses a call whose tool-call context does not carry the running agent. That call fails the try as `mcp-unverified`, before anything leaves the factory.
- Every call, refused ones too, is logged with its agent, tool, outcome and call id, but never its arguments or result.
- [FactoryMcpMeta](chapters/adapter/tools/FactoryMcpMeta.md) is Embabel's `ToolCallContextMcpMetaConverter` for the factory. It sends only `factory.agent` and `factory.call` as the call's `_meta`. The work id, the requirements and every board object stay on the factory's side.

## What you see

Each MCP call is logged as `MCP call agent=… tool=… outcome=… call=…`, without its arguments or result, and counted on `app.ai.mcp.call` by step, tool and outcome. A try that failed on a tool shows `tool-limit`, `tool-minimum` or `mcp-unverified` as its reason on the work page. The [guardrails](chapters/files/features/guardrails-feature.md) feature specifies the caps.

## Training

1. How does `boardLast` know which run's blackboard to read?
2. What stops a model that calls `boardLast` in a loop?
3. Why is `StepFailedException` a `ToolControlFlowSignal`?

### Answers

1. `FactoryTools` put `factory.work`, the process id, on the step's tool-call context. Embabel passes that context to the tool's `ToolCallContext` parameter, and `boardLast` asks the platform for that process.
2. `CountedTool` fails the try as `tool-limit` on its sixth call in that try. Embabel's tool loop also stops a model call after 20 tool calls in all.
3. Embabel hands any other exception a tool throws back to the model as the tool's reply. A control-flow signal passes through the tool loop instead, so the try fails with the reason the factory decided.

## Exercise

An MCP server's operator asks the factory to send the work id with every call, so they can correlate calls by work. Decide what you tell them, and which piece decides.

### Answer

The factory does not send it. `FactoryMcpMeta` is the only thing that turns the tool-call context into an MCP call's `_meta`, and it sends the running agent and the call's id, nothing else. The work id is on the step's tool-call context, but the converter leaves it out, so a server never learns which work a call was for. The operator can correlate the calls of one step by agent and call id, and the factory's own logs hold the rest.
