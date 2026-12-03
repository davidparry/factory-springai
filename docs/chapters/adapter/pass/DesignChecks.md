# DesignChecks

Package `com.davidparry.factory.adapter.pass`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/pass/DesignChecks.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/pass/DesignChecks.java).

## The type

The validators of the design outputs' constraints, which check an output against what the run holds: the requirements, the component draft and the task plan on the blackboard of the process the output was made for. Embabel validates a model's answer before it hands it over, tells the model what was wrong and asks once more, so a design guard's reason reaches the model the way a schema error does. Outside a run there is nothing to check against, and every output passes.

Nested class `DesignChecks.Cites`: A component draft cites only requirement ids the run's requirements hold.

- `boolean isValid(ComponentDraft draft, ConstraintValidatorContext context)`

Nested class `DesignChecks.Traces`: A task plan cites only requirement ids the run's component draft cites.

- `boolean isValid(TaskPlan plan, ConstraintValidatorContext context)`

Nested class `DesignChecks.Covers`: A traceability report covers exactly what the run's component draft cites.

- `boolean isValid(TraceabilityReport report, ConstraintValidatorContext context)`

Registered as a `ConstraintValidator` service in [META-INF/services/jakarta.validation.ConstraintValidator](../../../../factory-core/src/main/resources/META-INF/services/jakarta.validation.ConstraintValidator).

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Jakarta Validation.** The constraint annotations and ConstraintValidators on the design records. Embabel validates a bound reply against them and asks the model again with the violations, which is how a draft that cites no requirement, or a plan that misses one, is retried. DesignChecks uses `ConstraintValidator` in this file.
- **Embabel Agent.** Runs the factory pass. FactoryPass is an @Agent whose @Action methods move a run between @State records; the AgentPlatform starts it as an AgentProcess on its own Blackboard, plans the next action after each one, and stops it at its Budget or at an EarlyTerminationPolicy. The Ai and PromptRunner interfaces render a step's template on its role's LlmService and bind the reply, asking again when it breaks a constraint. Awaitables hold a run for a person, AgentProcessSnapshotStore and ContextRepository are the SPIs every memory backend implements, Tool, DelegatingTool and @LlmTool are the tools a step may call, and the AgenticEventListener events drive the notices, the archive, board events and the factory's meters. DesignChecks uses `AgentProcess` in this file.

## Training

1. What is `DesignChecks` responsible for?
2. Which types does `DesignChecks` nest?
3. How is `DesignChecks` registered?

### Answers

1. The validators of the design outputs' constraints, which check an output against what the run holds: the requirements, the component draft and the task plan on the blackboard of the process the output was made for.
2. `Cites`, `Traces`, `Covers`.
3. [META-INF/services/jakarta.validation.ConstraintValidator](../../../../factory-core/src/main/resources/META-INF/services/jakarta.validation.ConstraintValidator) in `factory-core` names it, so `ServiceLoader` loads it as a `ConstraintValidator` service.
