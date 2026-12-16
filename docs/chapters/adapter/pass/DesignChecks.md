# DesignChecks

Package `com.davidparry.factory.adapter.pass`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/pass/DesignChecks.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/pass/DesignChecks.java).

## The type

The validators of the design outputs' constraints, which check an output against what the run holds: the requirements, the component draft and the task plan on the blackboard of the process the output was made for. Embabel validates a model's answer before it hands it over, tells the model what was wrong and asks once more, so a design guard's reason reaches the model the way a schema error does. Outside a run there is nothing to check against, and every output passes.

Nested class `DesignChecks.Cites`: A component draft cites only requirement ids the run's requirements hold.

- `boolean isValid(ComponentDraft draft, ConstraintValidatorContext context)`

Nested class `DesignChecks.Traces`: A task plan cites only requirement ids the run's component draft cites.

- `boolean isValid(TaskPlan plan, ConstraintValidatorContext context)`

Nested class `DesignChecks.Fits`: A technical design copies the survey and cites only ids the component draft cites.

- `boolean isValid(TechnicalDesign design, ConstraintValidatorContext context)`

Nested class `DesignChecks.Covers`: A traceability report covers exactly what the run's component draft cites.

- `boolean isValid(TraceabilityReport report, ConstraintValidatorContext context)`

Registered as a `ConstraintValidator` service in [META-INF/services/jakarta.validation.ConstraintValidator](../../../../factory-core/src/main/resources/META-INF/services/jakarta.validation.ConstraintValidator).

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Jakarta Validation.** The constraint annotations and ConstraintValidators on the design records. Embabel validates a bound reply against them and asks the model again with the violations, which is how a draft that cites no requirement, or a plan that misses one, is retried. DesignChecks uses `ConstraintValidator` in this file.
- **Embabel platform and processes.** The AgentPlatform holds the agents and runs their processes. createAgentProcess starts one from ProcessOptions, which carry its Budget, its early-termination policies, its tool-call context, its context id and the Identities it runs for, and run carries it on the caller's thread until it reaches a goal, waits or stops. EmbabelRuns starts, resumes and restarts each pass this way, with the run's owner as its User, and binds the requirements onto the process so its event listeners hear them; AgentInvocation runs the improvement agent to its goal in one call. In `DesignChecks`: `AgentProcess` in `check`.
- **Embabel blackboard.** A process's working memory: the typed objects its actions take and return, oldest first. last reads the newest object of a type, objectsOfType reads them all, and a hidden object stays out of what the planner and the actions see. A run's blackboard holds its requirements, people's answers and decisions, each step's tries and output, and its stage, and the factory reads a run's state from it rather than from tables of its own. In `DesignChecks`: `Blackboard` in `check`.

## Training

1. What is `DesignChecks` responsible for?
2. Which types does `DesignChecks` nest?
3. How is `DesignChecks` registered?
4. Which Embabel pieces does `DesignChecks` use, and where?

### Answers

1. The validators of the design outputs' constraints, which check an output against what the run holds: the requirements, the component draft and the task plan on the blackboard of the process the output was made for.
2. `Cites`, `Traces`, `Fits`, `Covers`.
3. [META-INF/services/jakarta.validation.ConstraintValidator](../../../../factory-core/src/main/resources/META-INF/services/jakarta.validation.ConstraintValidator) in `factory-core` names it, so `ServiceLoader` loads it as a `ConstraintValidator` service.
4. Embabel platform and processes: `AgentProcess` in `check`. Embabel blackboard: `Blackboard` in `check`.
