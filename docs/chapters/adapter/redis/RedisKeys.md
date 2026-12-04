# RedisKeys

Package `com.davidparry.factory.adapter.redis`. Source: [backends/factory-redis/src/main/java/com/davidparry/factory/adapter/redis/RedisKeys.java](../../../../backends/factory-redis/src/main/java/com/davidparry/factory/adapter/redis/RedisKeys.java).

## The type

Redis key names, each starting with the configured prefix. Every key for one work, context or spend key carries that id as its hash tag, so a Redis cluster keeps them in one slot and one script can touch them all.

Package-private and protected members:

- `String tagged(String kind, String id, String part)`: One part of what a snapshot, context, spend or propositions key keeps, such as the latest snapshot.
- `String shared(String kind, String part)`: A key shared by everything of one kind.

## Training

1. What is `RedisKeys` responsible for?
2. Which package-private or protected methods does `RedisKeys` declare?
3. What does the test `theKeysOfOneIdShareAClusterSlotSoOneScriptCanTouchThemAll` cover?

### Answers

1. Redis key names, each starting with the configured prefix.
2. `tagged`, `shared`.
3. `theKeysOfOneIdShareAClusterSlotSoOneScriptCanTouchThemAll` in [backends/factory-redis/src/test/java/com/davidparry/factory/adapter/redis/RedisKeysTest.java](../../../../backends/factory-redis/src/test/java/com/davidparry/factory/adapter/redis/RedisKeysTest.java) is the first test of `RedisKeys`. It exercises the behavior named by that method: the keys of one id share a cluster slot so one script can touch them all. Other tests in that file: `anIdWithBracesStillKeepsItsKeysInOneSlot`, `sharedKeysCarryNoTag`, `aPrefixNeedsTextAndNoBraces`.
