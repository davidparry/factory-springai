# PassLocks

Package `com.davidparry.factory.domain.run`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/run/PassLocks.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/run/PassLocks.java).

## The type

One pass of a work's run at a time, across every instance that shares the board store: a pass that starts while another pass of its work runs waits for that one to end, then runs on what the board holds by then. Passes of different works do not wait for each other. Each work's renewable lease is kept on a board of its own, `pass-lease-<sha256 of the work id>`. The work board can also carry a fence that prevents a displaced graph pass from writing at a newer head. Reentering the same work on the holding thread shares the outer owner's turn.

Public surface:

- `String PREFIX = "pass-lease-"`: The prefix of every work's lease board, which no run's work may start with.
- `<T> T withLock(WorkId work, Supplier<T> pass)`: Runs `pass` holding `work`'s turn, and gives the turn back when it returns or throws.
- `static PassLocks none()`: Locks that hold nothing, so every pass runs at once, for a caller that never overlaps itself.
- `static WorkId board(WorkId work)`: The board that keeps `work`'s turn.
- `static boolean reserved(WorkId work)`: Whether `work` is a work's lease board rather than a run's.

Implemented by [BoardPassLocks](../../adapter/memory/BoardPassLocks.md).

## Training

1. What is `PassLocks` responsible for?
2. Which methods does `PassLocks` expose?
3. Which classes implement `PassLocks`?

### Answers

1. One pass of a work's run at a time, across every instance that shares the board store: a pass that starts while another pass of its work runs waits for that one to end, then runs on what the board holds by then.
2. `withLock`, `none`, `board`, `reserved`.
3. `BoardPassLocks`.
