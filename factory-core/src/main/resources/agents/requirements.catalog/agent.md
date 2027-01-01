---
id: requirements.catalog
model-role: decision
mcp-tools: [lookupTerm]
# The factory does not start unless this agent's output passes these checks.
required-checks: [catalog-guard]
memories:
  read:
    - { slice: requirements, priority: required }
  read-all:
    - prior-qa
  write: []
# How this agent's earlier steps ended and what they taught, kept out of its prompts until
# factory.memory.v2.compose.agents names it.
episodes: { staged: true }
human:
  ask:
    - when: failed
      page: |
        The catalog step stopped on **{{work}}**. Its last try failed for this reason:

        {{reason}}

        Choose needs-info and tell the catalog step what it got wrong, such as which behaviors the request asks for, or that the catalog held no requirement yet; it reads your note on its next try. Choose proceed to try again without a note, once you have fixed what the reason names, such as a sandbox directory that could not be created. Reject ends the run.
    - when:
        output:
          required: [overlaps]
          properties:
            overlaps:
              minItems: 1
      page: |
        **{{agent}}** found that the request on **{{work}}** repeats or contradicts requirements already in the spec catalog. It wrote nothing for those behaviors, and it changed none of these requirements:

        {{output/overlaps}}

        It wrote the request's other behaviors as new requirements:

        {{output/criteria}}

        Approve to keep the existing requirements as they are. Choose needs-info and say what to write instead, such as which requirement stands, or what new requirement to write in its place; the catalog step reads your note on its next try. Reject ends the run.
    - when: confirm
      page: |
        **{{agent}}** wrote these requirements into the spec catalog on **{{work}}**. Design starts only from requirements a person confirmed.

        {{reason}}

        Approve to confirm them: the spec catalog then records each one as accepted by a person and its ask as confirmed. Choose needs-info and say what to change, and the catalog step writes them again, or reject to end the run.
---
