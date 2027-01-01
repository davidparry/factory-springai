# SecurityBrief

Package `com.davidparry.factory.domain.assurance`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/assurance/SecurityBrief.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/assurance/SecurityBrief.java).

## The type

What the Security Agent reads at one checkpoint.

Public surface:

- `SecurityBrief(String checkpoint, String evidence, List<SecurityFinding> known, List<String> required, String subject, Boolean autoApprove)`
- `SecurityBrief(String checkpoint, String evidence, List<SecurityFinding> known, List<String> required, String subject)`: A brief whose run auto-approves a critical proposal.
- `String render()`

## Training

1. What is `SecurityBrief` responsible for?
2. Which methods does `SecurityBrief` expose?
3. Which project types use `SecurityBrief`?

### Answers

1. What the Security Agent reads at one checkpoint.
2. `render`.
3. [AgentConfig](../../config/AgentConfig.md), [Assurance](../../adapter/assurance/Assurance.md) and [AssuredImprovement](../../adapter/assurance/AssuredImprovement.md).
