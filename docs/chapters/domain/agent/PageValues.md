# PageValues

Package `com.davidparry.factory.domain.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/agent/PageValues.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/agent/PageValues.java).

## The type

What a request page's placeholders read: `{{work}}`, `{{agent}}`, `{{step}}`, `{{reason}}`, `{{tries}}`, and `{{output}}` or a JSON Pointer into it.

Public surface:

- `PageValues(String work, String agent, String step, String reason, int tries, String output)`

## Training

1. What is `PageValues` responsible for?
2. How is a `PageValues` constructed?
3. Which project types use `PageValues`?

### Answers

1. What a request page's placeholders read: `{{work}}`, `{{agent}}`, `{{step}}`, `{{reason}}`, `{{tries}}`, and `{{output}}` or a JSON Pointer into it.
2. `PageValues(String work, String agent, String step, String reason, int tries, String output)`
3. [HumanPage](HumanPage.md), [HumanRequests](../../adapter/pass/HumanRequests.md) and [MarkdownPage](../../adapter/human/MarkdownPage.md).
