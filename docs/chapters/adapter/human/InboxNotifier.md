# InboxNotifier

Package `com.davidparry.factory.adapter.human`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/human/InboxNotifier.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/human/InboxNotifier.java).

## The type

Sends each notice to the inboxes its request names, or to `factory.hitl.default-inboxes` when it names none, off the pass's thread, so sending never slows or fails a run. An inbox hears only the events it is configured for, `opened` unless it says otherwise.

Public surface:

- `InboxNotifier(Map<String, Inbox> inboxes, List<String> defaults, Executor executor, HumanLinks links, NoticeListener listener, Clock clock, Sleeper sleeper, Retries retries, RandomGenerator random)`
- `void opened(HumanNotice notice)`
- `void decided(HumanNotice notice)`
- `boolean onStatusTopic(List<String> names)`
- `List<String> recipients(List<String> names)`
- `void close()`: Interrupts the sends still waiting to retry, when the executor is this notifier's own.

Nested record `InboxNotifier.Retries`: How a notice is retried: the first wait, doubled each time up to `longest`, each with jitter, for at most `attempts` attempts and `giveUp` in all.

- `Retries(Duration first, Duration longest, int attempts, Duration giveUp)`
- `Retries DEFAULT`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **SLF4J.** The logging API. Adapters log. The domain does not. InboxNotifier uses `Logger` in this file.

## Training

1. What is `InboxNotifier` responsible for?
2. Which methods does `InboxNotifier` expose?
3. What does the test `aSentNoticeIsRecordedOnTheLinksIndexWorkAndMetered` cover?

### Answers

1. Sends each notice to the inboxes its request names, or to `factory.hitl.default-inboxes` when it names none, off the pass's thread, so sending never slows or fails a run.
2. `opened`, `decided`, `onStatusTopic`, `recipients`, `close`.
3. `aSentNoticeIsRecordedOnTheLinksIndexWorkAndMetered` in [factory-core/src/test/java/com/davidparry/factory/adapter/human/InboxNotifierTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/human/InboxNotifierTest.java) is the first test of `InboxNotifier`. It exercises the behavior named by that method: a sent notice is recorded on the links index work and metered. Other tests in that file: `anAttemptWorthRepeatingBacksOffOrWaitsAsAsked`, `aRefusalIsNotTriedAgainAndAThrowingInboxIsTriedAgain`, `retriesStopAtTheAttemptCapOrBeforeTheRequestExpires`, `anInterruptedWaitEndsTheDelivery`, `eachInboxIsPacedToItsServicesRate`, `aNoticeGoesToTheDefaultsWhenItNamesNoneAndOnlyToInboxesThatHearIt`, `aSendTheExecutorTurnsAwayIsRecordedAsFailed`, `aResultThatCannotBeRecordedIsStillMetered`, `theStatusTopicIsFoundAmongTheNamedOrDefaultInboxes`, `eachInboxANoticeReachesIsARecipientOfItsOwnLinkAndAnUnknownNameIsNone`, `closingStopsTheNotifiersOwnExecutorOnly`, `theBackoffDoublesUpToTheLongestWaitWithJitter`, `aMemoryInboxKeepsEveryNoticeAndTheNewestLinkPerWork`.
