# HumanNotifier

Package `com.davidparry.factory.domain.run`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/run/HumanNotifier.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/run/HumanNotifier.java).

## The type

Tells people about a request through the inboxes its rule names. Sending never slows or fails the run: an adapter sends off the caller's thread and records each delivery on the link's index work.

Public surface:

- `void opened(HumanNotice notice)`: A request opened, or its link was issued again: send the link to the request's inboxes.
- `void decided(HumanNotice notice)`: A person decided: tell the inboxes that asked to hear about decisions.
- `boolean onStatusTopic(List<String> inboxes)`: Whether one of `inboxes` is the status topic, which carries the link on the run's status notice; an empty list stands for the default inboxes.
- `default List<String> recipients(List<String> inboxes)`: The inboxes a notice to `inboxes` reaches, by name, each of which is issued a link of its own: the named ones that exist, or the default inboxes when the list is empty.
- `static HumanNotifier none()`: A notifier that tells nobody.

Implemented by [InboxNotifier](../../adapter/human/InboxNotifier.md).

## Training

1. What is `HumanNotifier` responsible for?
2. Which methods does `HumanNotifier` expose?
3. What does the test `theNotifierThatTellsNobodyTakesEveryNoticeAndNeverPutsTheLinkOnTheStatusTopic` cover?

### Answers

1. Tells people about a request through the inboxes its rule names.
2. `opened`, `decided`, `onStatusTopic`, `recipients`, `none`.
3. `theNotifierThatTellsNobodyTakesEveryNoticeAndNeverPutsTheLinkOnTheStatusTopic` in [factory-core/src/test/java/com/davidparry/factory/domain/run/HumanNotifierTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/run/HumanNotifierTest.java) is the first test of `HumanNotifier`. It exercises the behavior named by that method: the notifier that tells nobody takes every notice and never puts the link on the status topic.
