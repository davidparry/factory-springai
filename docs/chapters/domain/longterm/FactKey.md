# FactKey

Package `com.davidparry.factory.domain.longterm`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/longterm/FactKey.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/longterm/FactKey.java).

## The type

What a statement is about: an entity, what is said of it, and the qualifiers that narrow where it applies. Its `subject()` is the canonical text a proposition is stored under: the entity, then `:predicate` when there is one, then `[name=value;...]` with the qualifiers in name order. Statements decide each other only under the same key, so a qualified statement, such as an exception for one region, sits beside the unqualified rule instead of replacing it.

Public surface:

- `FactKey(String entity, String predicate, SortedMap<String, String> qualifiers)`
- `static FactKey of(String entity, String predicate)`
- `FactKey qualifiedBy(String name, String value)`: This key narrowed to where `name` is `value`.
- `static FactKey parse(String subject)`: The key `subject` names; `subject()` gives it back in canonical form.
- `String subject()`
- `String toString()`

## Training

1. What is `FactKey` responsible for?
2. Which methods does `FactKey` expose?
3. What does the test `theSubjectsTheFactoryWritesParseBackToThemselves` cover?

### Answers

1. What a statement is about: an entity, what is said of it, and the qualifiers that narrow where it applies.
2. `of`, `qualifiedBy`, `parse`, `subject`, `toString`.
3. `theSubjectsTheFactoryWritesParseBackToThemselves` in [factory-core/src/test/java/com/davidparry/factory/domain/longterm/FactKeyTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/longterm/FactKeyTest.java) is the first test of `FactKey`. It exercises the behavior named by that method: the subjects the factory writes parse back to themselves. Other tests in that file: `anEntityThePredicateSaidOfItAndQualifiersInNameOrderMakeTheSubject`, `aKeyWithoutAnEntityOrWithAQualifierItCannotWriteIsRefused`, `aPropositionReadsItsKeyFromItsSubject`.
