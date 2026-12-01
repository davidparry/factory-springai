# TokenBudget

Package `com.davidparry.factory.adapter.llm`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/llm/TokenBudget.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/llm/TokenBudget.java).

## The type

Tokens one model may spend over a rolling minute, day and month, prompt and completion together, as `factory.models.token-budgets` sets them. The `TokenLedger` counts this process's spend, or every instance's when they share a `SpendStore`. Any limit may be `null` for none.

Public surface:

- `TokenBudget(Long perMinute, Long perDay, Long perMonth)`
- `Long limit(SpendWindow window)`: The limit over `window`, or `null` for none.

## Training

1. What is `TokenBudget` responsible for?
2. Which methods does `TokenBudget` expose?
3. Which project types use `TokenBudget`?

### Answers

1. Tokens one model may spend over a rolling minute, day and month, prompt and completion together, as `factory.models.token-budgets` sets them.
2. `limit`.
3. [ModelRouter](ModelRouter.md) and [ModelsProperties](../../config/ModelsProperties.md).
