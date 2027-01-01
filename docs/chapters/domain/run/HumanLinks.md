# HumanLinks

Package `com.davidparry.factory.domain.run`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/run/HumanLinks.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/run/HumanLinks.java).

## The type

The index works that let a link's token find its request: `human-link-<sha256>` holds a `LinkTarget`, then the link's `HumanDelivery` records. They are ordinary board works, so every board backend keeps them. Run intake refuses work ids with this prefix.

Public surface:

- `String PREFIX = "human-link-"`: The prefix of every link's index work, which no run's work may start with.
- `MemoryId LINK = new MemoryId("human-link")`: The slice an index work keeps its target and deliveries in.
- `HumanLinks(MemoryStore memory, MemoryCodec codec)`
- `static WorkId work(String hash)`: The index work of the link whose token hashes to `hash`.
- `static boolean reserved(WorkId work)`: Whether `work` is a link's index work rather than a run's.
- `void create(String hash, WorkId run, String request, String holder)`: Starts the index work of a new link, issued to `holder`.
- `Optional<LinkTarget> target(String hash)`: The work and request the link with `hash` answers, if it was issued.
- `void delivered(WorkId linkWork, HumanDelivery delivery)`: Records how a notice went for one inbox.
- `List<HumanDelivery> deliveries(String hash)`: Every delivery recorded for the link with `hash`, oldest first.

## Training

1. What is `HumanLinks` responsible for?
2. Which methods does `HumanLinks` expose?
3. Which project types use `HumanLinks`?

### Answers

1. The index works that let a link's token find its request: `human-link-<sha256>` holds a `LinkTarget`, then the link's `HumanDelivery` records.
2. `work`, `reserved`, `create`, `target`, `delivered`, `deliveries`.
3. [ApprovalResumeJobs](ApprovalResumeJobs.md), [HitlConfig](../../config/HitlConfig.md), [HumanDesk](HumanDesk.md), [HumanGate](HumanGate.md), [InboxNotifier](../../adapter/human/InboxNotifier.md), [IntakePump](IntakePump.md) and [MemoryStoreContract](../../contract/MemoryStoreContract.md).
