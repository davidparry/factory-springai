# SecureRequestTokens

Package `com.davidparry.factory.adapter.human`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/human/SecureRequestTokens.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/human/SecureRequestTokens.java).

## The type

Request ids and link tokens as random version 4 GUIDs, which `UUID.randomUUID()` draws from a `SecureRandom`. Only the token's SHA-256 is kept; a token that is not a version 4 GUID has no hash, so it is turned away before any lookup.

Public surface:

- `Issued issue()`
- `Issued reissue(String request)`
- `Optional<String> hash(String token)`

## Training

1. What is `SecureRequestTokens` responsible for?
2. Which methods does `SecureRequestTokens` expose?
3. Which project types use `SecureRequestTokens`?

### Answers

1. Request ids and link tokens as random version 4 GUIDs, which `UUID.randomUUID()` draws from a `SecureRandom`.
2. `issue`, `reissue`, `hash`.
3. [HitlConfig](../../config/HitlConfig.md).
