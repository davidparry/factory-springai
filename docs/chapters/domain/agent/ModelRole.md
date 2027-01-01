# ModelRole

Package `com.davidparry.factory.domain.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/agent/ModelRole.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/agent/ModelRole.java).

## The type

How an agent is allowed to use a model, which decides temperature and which configured model it gets. Several agents can share one role (every design-branch agent shares `DESIGN`).

Public surface:

- `DESIGN`: Produces the component draft, risks and task plan.
- `REVIEW`: Reviewers and judges of architecture: the design review, the architecture review and the delivery review.
- `DECISION`: The judge: produces the readiness verdict, the traceability check and the memory selector's choices.
- `double resolveTemperature(Double configured)`: Resolves the temperature actually sent to the provider.

## Training

1. What is `ModelRole` responsible for?
2. Which methods does `ModelRole` expose?
3. What does the test `theJudgeIsAlwaysDeterministicNoMatterWhatIsConfigured` cover?

### Answers

1. How an agent is allowed to use a model, which decides temperature and which configured model it gets.
2. `resolveTemperature`.
3. `theJudgeIsAlwaysDeterministicNoMatterWhatIsConfigured` in [factory-core/src/test/java/com/davidparry/factory/domain/agent/ModelRoleTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/agent/ModelRoleTest.java) is the first test of `ModelRole`. It exercises the behavior named by that method: the judge is always deterministic no matter what is configured. Other tests in that file: `designHonoursItsConfiguredTemperature`, `designFallsBackToAConservativeDefault`, `reviewHonoursItsConfiguredTemperatureLikeDesign`, `reviewFallsBackToTheSameDefaultAsDesign`.
