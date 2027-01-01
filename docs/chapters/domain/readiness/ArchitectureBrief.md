# ArchitectureBrief

Package `com.davidparry.factory.domain.readiness`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/readiness/ArchitectureBrief.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/readiness/ArchitectureBrief.java).

## The type

What the rest of a run reads about a repository: the survey's narrative, or empty when this work has no repository. A later step prepends `narrative()` to the requirements. The hash of that picture lives in long-term memory, not in this record.

Public surface:

- `ArchitectureBrief(String narrative)`
- `boolean empty()`: Whether this brief adds nothing ahead of the requirements.

## Training

1. What is `ArchitectureBrief` responsible for?
2. Which methods does `ArchitectureBrief` expose?
3. Which project types use `ArchitectureBrief`?

### Answers

1. What the rest of a run reads about a repository: the survey's narrative, or empty when this work has no repository.
2. `empty`.
3. [AgentConfig](../../config/AgentConfig.md), [ArchitectureBriefGuard](ArchitectureBriefGuard.md), [ArchitectureSurveys](../../adapter/readiness/ArchitectureSurveys.md), [CheckoutSessions](../../adapter/agent/CheckoutSessions.md), [FactoryRoute](../../adapter/graph/FactoryRoute.md), [SessionRepositories](SessionRepositories.md) and [SurveySteps](../../adapter/graph/SurveySteps.md).
