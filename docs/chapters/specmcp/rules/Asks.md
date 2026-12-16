# Asks

Package `com.davidparry.factory.specmcp.rules`. Source: [factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/rules/Asks.java](../../../../factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/rules/Asks.java).

## The type

The rules that connect an ask to the requirements derived from it, all deterministic: the review a proposal gets before it may be accepted without a vote, the readiness an ask derives from its children, and what a changed wording withdraws. What a request means, how to split it and whether a split covers it, is the caller's judgment and the user's; these rules record those decisions and never make them.

Public surface:

- `static Requirement newAsk(String id, String request, Decomposition.Mode mode)`: A new ask preserving `request`, worded from the text so it passes every rule an actionable requirement does: the title is the request's first clause, the story names the request, and the criteria follow from the children.
- `static String titleFromRequest(String request)`: The request's first sentence or clause as a title, capitalised and cut at a word boundary.
- `static String storyFromRequest(String request)`: The story an ask carries: it names the request and what delivering it means.
- `static List<String> askCriteria(Requirement ask, List<Requirement> children)`: An ask's criteria, derived from its accepted children so they cannot disagree with them: one per child, and the refusal every ask holds to while a child is still pending.
- `static ProposalReview reviewProposal(Proposal proposal, String request, Spec spec, String ownId, List<Proposal> siblings)`: Review `proposal` against the requirements already in `spec`, other than the one it may become, and the other proposals of the same ask.
- `static boolean autoAcceptable(List<String> structural, ProposalReview review)`: Whether a proposal may be accepted without a vote: nothing structural and nothing blocking.
- `static boolean sameWording(String a, String b)`: Whether two wordings read the same once whitespace, case and a closing period are set aside.
- `static Requirement requirementFrom(Proposal proposal, String id, String parent)`: `proposal` as the requirement it becomes once accepted.
- `static Proposal proposalFrom(Requirement requirement, long number, Proposal.Status status)`: `requirement` as a proposal: how a hand-drafted child, or a reworded one, is recorded on its ask.
- `static OptionalInt proposalSlot(Requirement ask, Requirement child)`: The row a child placed under `ask` takes among its proposals, when one is there for it: the row with the same wording, or a pending bare title this child now words.
- `static String withdrawProposal(Proposal proposal, Proposal.Status status, String reason)`: `proposal` takes `status` with the reason given, a blank one recorded as none.
- `static String detachProposal(Proposal proposal, Proposal.Status status, String reason)`: The requirement standing for `proposal` is gone: the proposal no longer names it.
- `static void takeWording(Requirement child, Proposal proposal)`: `child` takes the wording of `proposal`; any acceptance it had was of other words.
- `static void accept(Requirement requirement, Acceptance.By by)`: `by` accepts `requirement` as it is worded now.
- `static void setState(Requirement ask, Decomposition.State state, Boolean confirmed)`: Move the decomposition of `ask` to `state`, recording the confirmation when one is given.
- `static Readiness readiness(Requirement ask, Spec spec)`: Whether `ask` is ready for implementation: its decomposition is complete; every derived requirement exists, names it as parent and carries an acceptance of its current wording, a user's in interactive mode; no blocking question is unanswered; no proposal is pending or rejected; and in interactive mode the user confirmed the coverage.
- `static Readiness settle(Requirement ask, Spec spec)`: Bring `ask` into line with its children in `spec`: `derived` lists every requirement naming it as parent, in the order they appear, its criteria follow them, and `ready` is recomputed.
- `static boolean invalidate(Requirement ask, Requirement child)`: The wording of `child` changed in meaning: its acceptance no longer stands, and the proposal that became it goes back to pending under the new wording.
- `static long nextProposalNumber(Requirement ask)`: One past the highest proposal number on `ask`.
- `static boolean reopen(Requirement ask, String request)`: The request of `ask` changed in meaning: the decomposition reopens and any confirmation is withdrawn, while the children and their acceptances stand.

Nested record `Asks.Readiness`: Whether an ask is ready for implementation, and when it is not, every reason why.

- `Readiness(boolean ready, List<String> reasons)`

Nested record `Asks.ProposalReview`: The findings on one proposal the rules can establish without reading for meaning.

- `ProposalReview(List<String> blocking, List<String> advisory)`
- `List<String> all()`: Every finding, the blocking ones first.

## Training

1. What is `Asks` responsible for?
2. Which methods does `Asks` expose?
3. What does the test `aTitleIsTheRequestsFirstClauseWithoutListMarkers` cover?

### Answers

1. The rules that connect an ask to the requirements derived from it, all deterministic: the review a proposal gets before it may be accepted without a vote, the readiness an ask derives from its children, and what a changed wording withdraws.
2. `newAsk`, `titleFromRequest`, `storyFromRequest`, `askCriteria`, `reviewProposal`, `autoAcceptable`, `sameWording`, `requirementFrom`, `proposalFrom`, `proposalSlot`, `withdrawProposal`, `detachProposal`, `takeWording`, `accept`, `setState`, `readiness`, `settle`, `invalidate`, `nextProposalNumber`, `reopen`.
3. `aTitleIsTheRequestsFirstClauseWithoutListMarkers` in [factory-spec-mcp/src/test/java/com/davidparry/factory/specmcp/rules/AsksTest.java](../../../../factory-spec-mcp/src/test/java/com/davidparry/factory/specmcp/rules/AsksTest.java) is the first test of `Asks`. It exercises the behavior named by that method: a title is the requests first clause without list markers. Other tests in that file: `aProposalIsReviewedAgainstTheSpecAndItsSiblings`, `aProposalNamingNothingTheRequestSaysIsFlaggedForScope`, `onlyAProposalWithNothingStructuralOrBlockingPassesWithoutAVote`, `lettersAndNumbersOfEveryKindMakeWords`, `aChildTakesTheRowItsWordingOrItsBareTitleAlreadyHas`, `aWithdrawnProposalKeepsAReasonOnlyWhenOneIsGiven`, `aStateMovesOnlyOnAnAskThatRecordsADecomposition`, `anAskIsReadyOnlyWhenEveryChildAndDecisionSaysSo`, `anAutomaticAskWithEveryChildAcceptedIsReady`, `anAskWithNoDecompositionIsNeverReadyAndSettlesWithoutOne`, `aRewordedChildLosesItsAcceptanceAndItsProposalGoesBackToPending`, `aChangedRequestReopensTheDecomposition`.
