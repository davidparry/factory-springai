# DynamoItems

Package `com.davidparry.factory.adapter.aws`. Source: [backends/factory-aws/src/main/java/com/davidparry/factory/adapter/aws/DynamoItems.java](../../../../backends/factory-aws/src/main/java/com/davidparry/factory/adapter/aws/DynamoItems.java).

## The type

Memory documents as DynamoDB items and back. Strings, numbers, booleans, lists and maps keep their types and null fields are left out. Numbers come back as their digits, which `MemoryDocuments` reads without losing any.

Package-private and protected members:

- `static Map<String, AttributeValue> item(Map<String, ?> fields)`
- `static Map<String, Object> fields(Map<String, AttributeValue> item)`
- `static AttributeValue value(Object value)`
- `static Object plain(AttributeValue value)`
- `static int size(Map<String, AttributeValue> item)`: At least the size DynamoDB counts against its item limit: names and strings in UTF-8, a number as its digits, and the overhead of lists and maps.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **AWS SDK `DynamoDbClient`.** DynamoDB tables: factory-spend holds the shared token ledger, one item per recorded spend, when factory.spend.backend is dynamodb, and the memory tables hold the board, contexts, propositions and context leases when a memory part uses dynamodb. The board, context and proposition stores write each change as one TransactWriteItems call, so its checks and writes land together or not at all; a lease changes with one conditional write. DynamoItems uses `AttributeValue` in this file.

## Training

1. What is `DynamoItems` responsible for?
2. Which package-private or protected methods does `DynamoItems` declare?
3. What does the test `aBoardEntryComesBackAsItWent` cover?

### Answers

1. Memory documents as DynamoDB items and back.
2. `item`, `fields`, `value`, `plain`, `size`.
3. `aBoardEntryComesBackAsItWent` in [backends/factory-aws/src/test/java/com/davidparry/factory/adapter/aws/DynamoItemsTest.java](../../../../backends/factory-aws/src/test/java/com/davidparry/factory/adapter/aws/DynamoItemsTest.java) is the first test of `DynamoItems`. It exercises the behavior named by that method: a board entry comes back as it went. Other tests in that file: `aContextEntryComesBackAsItWent`, `aPropositionKeepsEveryDigitOfItsNumbersAndItsSources`, `nullFieldsAreLeftOutAndAStoredNullReadsAsNull`, `anItemsSizeCountsNamesAndUtf8ValuesAtLeastAsDynamodbDoes`, `aNumberReadBackAsDigitsIsWrittenAsItsDigitsAndANullInsideAMapIsLeftOut`, `aValueWithNoDynamodbTypeIsRefused`, `aStoredTypeMemoryNeverWritesIsRefused`.
