# development.implement

Project prompt pack. Files: [factory-core/src/main/resources/agents/development.implement/agent.md](../../../factory-core/src/main/resources/agents/development.implement/agent.md) and [factory-core/src/main/resources/agents/development.implement/system.md](../../../factory-core/src/main/resources/agents/development.implement/system.md).

## The type

Agent id `development.implement`. Model role `design`. The loader reads `agent.md`, which must set `id` and `model-role`, requires a non-blank `system.md`, and loads exactly the `skills/<name>.md` files `agent.md` lists. A `human` block in the front matter holds the rules that stop the run at this agent's step for a person's decision, with the page, outcomes, answer form and inboxes of each; this pack's are below.

Front matter:

```yaml
id: development.implement
model-role: design
human:
  ask:
    - when:
        output:
          type: object
          required: [blocker]
          properties:
            blocker:
              type: object
              required: [target]
              properties:
                target:
                  const: REQUIREMENT
      outcomes: [needs-info, reject]
      page: |
        Implementation on **{{work}}** is blocked by requirement **{{output/blocker/ref}}** in `{{output/blocker/repository}}`.

        {{output/blocker/feedback}}

        Choose needs-info and enter the complete replacement Given/When/Then criteria for this requirement, one per line. The catalog will ask you to confirm the new wording before dependent work resumes. This request cannot approve the blocker or certify delivery. Reject ends the run.
    - when: failed
      outcomes: [needs-info, reject]
      page: |
        Development on **{{work}}** stopped before it could deliver:

        {{reason}}

        Choose needs-info to correct the input named in the reason, or reject. A note that replaces a blocked requirement must contain its complete Given/When/Then criteria, one per line. A new attempt still needs independent verification.
```

System prompt, first line:

Implement the confirmed requirements using the approved technical design, reviewed scenarios and tests, and observed RED outcomes in the message. Keep the change as small as possible; make the requested behavior work in production without unrelated changes. Apply feedback from earlier attempts to the replacement.

## Training

1. What model role does the `development.implement` pack use?
2. What is the first line of the system prompt?
3. Who loads this pack?

### Answers

1. `design`.
2. Implement the confirmed requirements using the approved technical design, reviewed scenarios and tests, and observed RED outcomes in the message. Keep the change as small as possible; make the requested behavior work in production without unrelated changes. Apply feedback from earlier attempts to the replacement.
3. `ClasspathAgentPackLoader` reads every `classpath*:agents/*/agent.md`, its sibling `system.md` and the `skills/*.md` files it lists; `AgentComposer` joins each pack to its `AgentBinding` from `AgentConfig` when the agent catalog is built at startup.
