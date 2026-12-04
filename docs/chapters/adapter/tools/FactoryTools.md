# FactoryTools

Package `com.davidparry.factory.adapter.tools`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/tools/FactoryTools.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/tools/FactoryTools.java).

## The type

Gives a step's prompt the tools its pack lists, then every MCP tool, each counted, capped and cut as `CountedTool` does, and MCP calls guarded by `GuardedMcpTool`. A tool id no bean provides fails at startup rather than mid-run. The tool context names the run and the agent, and MCP servers only ever see the agent and the call's id.

Public surface:

- `FactoryTools(Map<String, List<Tool>> bound, Supplier<List<Tool>> mcp, int cap, int maxResultTokens, ToolTrace trace)`
- `void requireBound(List<AgentPack> packs)`: Fails when a pack lists a tool no bean provides.
- `Equipped equip(PromptRunner runner, AgentPack pack, OperationContext context)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Embabel operation context.** What an action is handed while it runs: its process and blackboard, the platform's services, and the prompt runners and decision services it asks models through. FactoryPass's actions pass it to PassSteps, which opens each step's prompt on it, and ImprovementAgent's action receives an ActionContext, which can run a loop as a sub-process of its own. In `FactoryTools`: `OperationContext` in `equip`.
- **Embabel prompt runner.** One model call from an action. AgentPack opens a step's runner on LlmOptions.withLlmForRole and the agent's id, so the role resolver picks its model. rendering renders the pack's Jinja template from the step's values as the message, withSystemPrompt adds the system template TemplateRenderer renders, prompt contributors add the current date and long-term memory, and createObject binds the reply to the step's record, asking the model once more with what was wrong when the reply breaks the record's constraints. Each call that answers is an LlmInvocation on the process. Outside a run, Ai asks a model the same way, as FreshAi does for DICE. In `FactoryTools`: `PromptRunner` in `equip`.
- **Embabel tools.** A Tool is something a model may call during a prompt: @LlmTool turns a method into one, and a DelegatingTool wraps another. A ToolCallContext carries values to a tool from outside the prompt; a run's carries its work id, so BoardTools reads that run's blackboard. CountedTool counts each call against the step's cap and cuts a long result, and a tool's exception goes back to the model as its result, except a ToolControlFlowSignal, which is Embabel's to handle. In `FactoryTools`: `Tool` in `bound`, `mcp`, the constructor and `equip`.

## Training

1. What is `FactoryTools` responsible for?
2. Which methods does `FactoryTools` expose?
3. Which project types use `FactoryTools`?
4. Which Embabel pieces does `FactoryTools` use, and where?

### Answers

1. Gives a step's prompt the tools its pack lists, then every MCP tool, each counted, capped and cut as `CountedTool` does, and MCP calls guarded by `GuardedMcpTool`.
2. `requireBound`, `equip`.
3. [RunConfig](../../config/RunConfig.md).
4. Embabel operation context: `OperationContext` in `equip`. Embabel prompt runner: `PromptRunner` in `equip`. Embabel tools: `Tool` in `bound`, `mcp`, the constructor and `equip`.
