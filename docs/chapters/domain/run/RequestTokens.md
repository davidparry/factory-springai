# RequestTokens

Package `com.davidparry.factory.domain.run`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/run/RequestTokens.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/run/RequestTokens.java).

## The type

Issues the ids and link tokens of a person's requests, and hashes a token the way the link index stores it. Ids reach the domain from here because domain code may not draw random ids itself.

Public surface:

- `Issued issue()`: A fresh request id, and a fresh link token with its hash.
- `Issued reissue(String request)`: A fresh link token, and its hash, for a request that already has an id.
- `Optional<String> hash(String token)`: The hash the link index keeps for `token`; empty when `token` is not one this port could have issued, which a caller answers exactly as it answers an unknown one.

Nested record `RequestTokens.Issued`: A request id and the token of a link to it.

- `Issued(String request, String token, String hash)`
- `String toString()`: Leaves the token out.

Implemented by [SecureRequestTokens](../../adapter/human/SecureRequestTokens.md).

## Training

1. What is `RequestTokens` responsible for?
2. Which methods does `RequestTokens` expose?
3. What does the test `anIssuedLinksStringLeavesOutItsToken` cover?

### Answers

1. Issues the ids and link tokens of a person's requests, and hashes a token the way the link index stores it.
2. `issue`, `reissue`, `hash`.
3. `anIssuedLinksStringLeavesOutItsToken` in [factory-core/src/test/java/com/davidparry/factory/domain/run/RequestTokensTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/run/RequestTokensTest.java) is the first test of `RequestTokens`. It exercises the behavior named by that method: an issued links string leaves out its token.
