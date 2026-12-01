# ModelLimitsException

Package `com.davidparry.factory.adapter.llm`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/llm/ModelLimitsException.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/llm/ModelLimitsException.java).

## The type

Thrown when the limits check has disabled a model: its profile claims a larger window or output limit than the provider serves, its name is an alias the provider resolves to another id, or the provider serves a build other than the one the profile pins. Calls on that model are refused; other models in the category keep running.

Public surface:

- `ModelLimitsException(ModelRole role, String model, String detail)`
- `ModelRole role()`
- `String model()`

## Training

1. What is `ModelLimitsException` responsible for?
2. Which methods does `ModelLimitsException` expose?
3. What does the test `disablesARoleWhoseProfileClaimsMoreThanTheModelHas` cover?

### Answers

1. Thrown when the limits check has disabled a model: its profile claims a larger window or output limit than the provider serves, its name is an alias the provider resolves to another id, or the provider serves a build other than the one the profile pins.
2. `role`, `model`.
3. `disablesARoleWhoseProfileClaimsMoreThanTheModelHas` in [factory-core/src/test/java/com/davidparry/factory/adapter/llm/ModelLimitsVerifierTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/llm/ModelLimitsVerifierTest.java): A served window smaller than the profile's disables the model: the detail names both sizes, asking to use it throws `ModelLimitsException`, and the listener hears it as disabled.
