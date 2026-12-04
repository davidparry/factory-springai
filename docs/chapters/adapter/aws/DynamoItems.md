# DynamoItems

Package `com.davidparry.factory.adapter.aws`. Source: [backends/factory-aws/src/main/java/com/davidparry/factory/adapter/aws/DynamoItems.java](../../../../backends/factory-aws/src/main/java/com/davidparry/factory/adapter/aws/DynamoItems.java).

## The type

Fields as DynamoDB items and back, such as a process snapshot's head, and the size DynamoDB counts for an item. Strings, numbers, booleans, lists and maps keep their types and null fields are left out. A number comes back as its digits, so none is lost.

Package-private and protected members:

- `static Map<String, AttributeValue> item(Map<String, ?> fields)`
- `static Map<String, Object> fields(Map<String, AttributeValue> item)`
- `static AttributeValue value(Object value)`
- `static Object plain(AttributeValue value)`
- `static int size(Map<String, AttributeValue> item)`: At least the size DynamoDB counts against its item limit: names and strings in UTF-8, a number as its digits, and the overhead of lists and maps.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **AWS SDK `DynamoDbClient`.** DynamoDB tables: factory-spend holds the shared spend, one item per recorded call, when factory.spend.backend is dynamodb, and the memory tables hold run snapshots, contexts and propositions when a memory part uses dynamodb. A snapshot or a context is one versioned document whose body may span several items, and a save writes them in one TransactWriteItems call on the condition that the version is still the one it read. A proposition and the index item naming its context go in one transaction too. DynamoItems uses `AttributeValue` in this file.

## Training

1. What is `DynamoItems` responsible for?
2. Which package-private or protected methods does `DynamoItems` declare?
3. What does the test `aSnapshotHeadComesBackAsItWent` cover?

### Answers

1. Fields as DynamoDB items and back, such as a process snapshot's head, and the size DynamoDB counts for an item.
2. `item`, `fields`, `value`, `plain`, `size`.
3. `aSnapshotHeadComesBackAsItWent` in [backends/factory-aws/src/test/java/com/davidparry/factory/adapter/aws/DynamoItemsTest.java](../../../../backends/factory-aws/src/test/java/com/davidparry/factory/adapter/aws/DynamoItemsTest.java) is the first test of `DynamoItems`. It exercises the behavior named by that method: a snapshot head comes back as it went. Other tests in that file: `numbersKeepEveryDigit`, `nullFieldsAreLeftOutAndAStoredNullReadsAsNull`, `aStoredItemReadsBackAsPlainValues`, `aSetMemoryNeverWritesHasNoSize`, `anItemsSizeCountsNamesAndUtf8ValuesAtLeastAsDynamodbDoes`, `aValueWithNoDynamodbTypeIsRefused`, `aBodyChunkCountsItsBytesButIsNoField`.
