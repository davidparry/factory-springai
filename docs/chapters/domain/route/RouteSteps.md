# RouteSteps

Package `com.davidparry.factory.domain.route`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/route/RouteSteps.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/route/RouteSteps.java).

## The type

The one list of a run's steps, in the order a run first reaches them, and what each needs before it.

Public surface:

- `List<AgentId> ORDER`
- `List<String> NAMES = ORDER.stream().map(AgentId::value).toList()`
- `static AgentId needs(AgentId step)`: The step `step` needs; the survey needs nothing and names itself.
- `static boolean allows(AgentId from, AgentId to)`: Whether a run may go from `from` straight to `to`.

## Training

1. What is `RouteSteps` responsible for?
2. Which methods does `RouteSteps` expose?
3. What does the test `aSecurityCheckpointMayFollowOrPrecedeAnyStep` cover?

### Answers

1. The one list of a run's steps, in the order a run first reaches them, and what each needs before it.
2. `needs`, `allows`.
3. `aSecurityCheckpointMayFollowOrPrecedeAnyStep` in [factory-core/src/test/java/com/davidparry/factory/domain/route/RouteStepsTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/route/RouteStepsTest.java) is the first test of `RouteSteps`. It exercises the behavior named by that method: a security checkpoint may follow or precede any step.
