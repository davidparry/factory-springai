# RedisContextLocks

Package `com.davidparry.factory.adapter.redis`. Source: [backends/factory-redis/src/main/java/com/davidparry/factory/adapter/redis/RedisContextLocks.java](../../../../backends/factory-redis/src/main/java/com/davidparry/factory/adapter/redis/RedisContextLocks.java).

## The type

Redis leases, so every instance on the Redis takes its turn on a context. A lease outlives a holder that dies by at most `lease`; a live holder renews it every third of that, so long work keeps its turn. Unlike the Postgres locks, the work's writes are not rolled back if it throws.

Public surface:

- `RedisContextLocks(RedisConnectionFactory connections, String keyPrefix, Duration lease)`
- `void withLock(ContextId context, Runnable work)`
- `void close()`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **SLF4J.** The logging API. Adapters log. The domain does not. RedisContextLocks uses `Logger` in this file.
- **Spring Data Redis.** StringRedisTemplate, RedisScript, and RedisConnectionFactory on Lettuce, built by Boot from spring.data.redis.*. A board append or hide, a context save or addition, and a proposition save each run as one Lua script, so its checks and writes are one atomic step. The `RedisContextLocks` constructor takes `RedisConnectionFactory`.
- **Spring Integration `RedisLockRegistry`.** A lease lock in Redis that renews itself while its holder works. A holder that stops renewing loses the lock when the lease runs out. RedisContextLocks uses `RedisLockRegistry` in this file.
- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. RedisContextLocks uses `ThreadPoolTaskScheduler` in this file.

## Training

1. What is `RedisContextLocks` responsible for?
2. Which methods does `RedisContextLocks` expose?
3. What does the test `anInterruptedWaitRunsNothingAndKeepsTheInterrupt` cover?

### Answers

1. Redis leases, so every instance on the Redis takes its turn on a context.
2. `withLock`, `close`.
3. `anInterruptedWaitRunsNothingAndKeepsTheInterrupt` in [backends/factory-redis/src/test/java/com/davidparry/factory/adapter/redis/RedisContextLocksTest.java](../../../../backends/factory-redis/src/test/java/com/davidparry/factory/adapter/redis/RedisContextLocksTest.java) is the first test of `RedisContextLocks`. It exercises the behavior named by that method: an interrupted wait runs nothing and keeps the interrupt. Other tests in that file: `aRenewalInterruptedByTheReleaseIsNotAFailure`, `anyOtherRenewalFailureIsReported`. Tests in [backends/factory-redis/src/integration/java/com/davidparry/factory/adapter/redis/RedisContextLocksIT.java](../../../../backends/factory-redis/src/integration/java/com/davidparry/factory/adapter/redis/RedisContextLocksIT.java): `twoInstancesTakeTurnsOnAContext`, `aHolderKeepsItsTurnWhileItWorksPastTheLease`, `aLockLostWhileItsWorkRanIsReportedRatherThanFailingTheWork`, `aLeaseTooShortToRenewIsRefused`. [RedisContextLocksIT](../../../../backends/factory-redis/src/integration/java/com/davidparry/factory/adapter/redis/RedisContextLocksIT.java) also runs the 2 tests of [ContextLocksContract](../../contract/ContextLocksContract.md).
