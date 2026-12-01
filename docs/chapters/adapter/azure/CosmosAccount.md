# CosmosAccount

Package `com.davidparry.factory.adapter.azure`. Source: [backends/factory-azure/src/main/java/com/davidparry/factory/adapter/azure/CosmosAccount.java](../../../../backends/factory-azure/src/main/java/com/davidparry/factory/adapter/azure/CosmosAccount.java).

## The type

The Cosmos DB account the memory adapters write to. Its endpoint and key come from the environment, never from configuration files, so the key stays out of YAML, out of the actuator's property listings and out of `toString()`.

Public surface:

- `CosmosAccount(String endpoint, String key)`
- `String ENDPOINT = "AZURE_COSMOS_ENDPOINT"`
- `String KEY = "AZURE_COSMOS_KEY"`
- `static CosmosAccount fromEnvironment(Map<String, String> environment)`
- `String toString()`

## Training

1. What is `CosmosAccount` responsible for?
2. Which methods does `CosmosAccount` expose?
3. What does the test `theAccountIsReadFromTheEnvironment` cover?

### Answers

1. The Cosmos DB account the memory adapters write to.
2. `fromEnvironment`, `toString`.
3. `theAccountIsReadFromTheEnvironment` in [backends/factory-azure/src/test/java/com/davidparry/factory/adapter/azure/CosmosAccountTest.java](../../../../backends/factory-azure/src/test/java/com/davidparry/factory/adapter/azure/CosmosAccountTest.java) is the first test of `CosmosAccount`. It exercises the behavior named by that method: the account is read from the environment. Other tests in that file: `aMissingVariableIsNamedAndNothingElseIsGuessed`, `anAccountNeedsBothParts`, `theKeyStaysOutOfItsDescription`.
