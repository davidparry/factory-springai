# ReadinessVerdict

Package `com.davidparry.factory.domain.readiness`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/readiness/ReadinessVerdict.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/readiness/ReadinessVerdict.java).

## The type

Structured output of the readiness agent: its call on the requirements, how confident it is, what is missing, the acceptance criteria it cites, and why.

Public surface:

- `ReadinessVerdict(ReadinessStatus status, double confidence, List<String> missing, List<String> criteriaChecklist, String rationale)`

## Training

1. What is `ReadinessVerdict` responsible for?
2. How is a `ReadinessVerdict` constructed?
3. Which project types use `ReadinessVerdict`?

### Answers

1. Structured output of the readiness agent: its call on the requirements, how confident it is, what is missing, the acceptance criteria it cites, and why.
2. `ReadinessVerdict(ReadinessStatus status, double confidence, List<String> missing, List<String> criteriaChecklist, String rationale)`
3. [AgentConfig](../../config/AgentConfig.md), [CanaryConfig](../../config/CanaryConfig.md), [DecisionProposer](DecisionProposer.md), [FactoryRoute](../../adapter/graph/FactoryRoute.md), [GoldenCase](GoldenCase.md), [MeteredWorkflowObserver](../../observability/MeteredWorkflowObserver.md), [OpenQuestions](OpenQuestions.md), [ReadinessCanary](../../adapter/agent/ReadinessCanary.md) and 5 more.
