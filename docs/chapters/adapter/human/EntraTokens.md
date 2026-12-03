# EntraTokens

Package `com.davidparry.factory.adapter.human`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/human/EntraTokens.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/human/EntraTokens.java).

## The type

An Entra app's client-credentials tokens, one per scope, kept until a minute before they expire. The client secret is resolved by name at startup; neither it nor a token is ever logged.

Package-private and protected members:

- `String AUTHORITY = "https://login.microsoftonline.com"`
- `Optional<String> token(String scope)`: A token for `scope`; empty when Entra did not issue one.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Jackson.** Jackson 3's JsonMapper reads and writes the factory's JSON: the objects a context holds, intake messages, status notices and board events, DICE propositions in every store, a person's answers, and the summary a finished run is archived as. Its YAMLMapper writes and reads the properties at the top of each Obsidian note. Records bind through their canonical constructors; a stored context is read as a tree first, so each object's type name is checked before it is bound. EntraTokens uses `JacksonException` in this file.

## Training

1. What is `EntraTokens` responsible for?
2. Which package-private or protected methods does `EntraTokens` declare?
3. What does the test `anInterruptedTokenRequestIssuesNoTokenAndKeepsTheThreadInterrupted` cover?

### Answers

1. An Entra app's client-credentials tokens, one per scope, kept until a minute before they expire.
2. `token`.
3. `anInterruptedTokenRequestIssuesNoTokenAndKeepsTheThreadInterrupted` in [factory-core/src/test/java/com/davidparry/factory/adapter/human/EntraTokensTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/human/EntraTokensTest.java) is the first test of `EntraTokens`. It exercises the behavior named by that method: an interrupted token request issues no token and keeps the thread interrupted. Other tests in that file: `aHeldTokensStringLeavesOutItsValue`.
