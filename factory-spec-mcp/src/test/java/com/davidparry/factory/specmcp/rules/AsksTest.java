package com.davidparry.factory.specmcp.rules;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.specmcp.catalog.Acceptance;
import com.davidparry.factory.specmcp.catalog.Decomposition;
import com.davidparry.factory.specmcp.catalog.Proposal;
import com.davidparry.factory.specmcp.catalog.Requirement;
import com.davidparry.factory.specmcp.catalog.Spec;

import static com.davidparry.factory.specmcp.rules.Requirements.accepted;
import static com.davidparry.factory.specmcp.rules.Requirements.actionable;
import static com.davidparry.factory.specmcp.rules.Requirements.ask;
import static com.davidparry.factory.specmcp.rules.Requirements.child;
import static com.davidparry.factory.specmcp.rules.Requirements.proposal;
import static com.davidparry.factory.specmcp.rules.Requirements.question;
import static com.davidparry.factory.specmcp.rules.Requirements.spec;
import static org.assertj.core.api.Assertions.assertThat;

class AsksTest {

    @Test
    void aTitleIsTheRequestsFirstClauseWithoutListMarkers() {
        assertThat(Asks.titleFromRequest("shoppers pay. Then refund")).isEqualTo("Shoppers pay");
        assertThat(Asks.titleFromRequest("(1). -. *. 1 2. pay by card")).isEqualTo("Pay by card");
        assertThat(Asks.titleFromRequest("- * 3) pay,")).isEqualTo("Pay");
        assertThat(Asks.titleFromRequest("\"pay\" now")).isEqualTo("\"pay\" now");
        assertThat(Asks.titleFromRequest("1)")).isEmpty();
        assertThat(Asks.titleFromRequest("é" + " word".repeat(40))).hasSize(71).startsWith("É word");
    }

    @Test
    void aProposalIsReviewedAgainstTheSpecAndItsSiblings() {
        Requirement existing = actionable("REQ-001");
        existing.title = "Pay by card";
        Spec spec = spec(ask("ASK-001", Decomposition.Mode.AUTOMATIC), existing, actionable("REQ-009"));
        Proposal sameTitle = proposal(1, "pay  by card.", Proposal.Status.PENDING);
        assertThat(Asks.reviewProposal(sameTitle, "Shoppers pay by card", spec, "REQ-009", List.of()).blocking())
            .containsExactly("duplicates REQ-001: the same title");
        Proposal sharedCriterion = proposal(2, "Refund the card", Proposal.Status.PENDING);
        sharedCriterion.acceptanceCriteria = List.of(existing.acceptanceCriteria.getFirst());
        assertThat(Asks.reviewProposal(sharedCriterion, "Shoppers pay by card", spec, "REQ-009", List.of()).blocking())
            .containsExactly("duplicates REQ-001: shares the criterion \"" + existing.acceptanceCriteria.getFirst() + "\"");
        Proposal mine = proposal(3, "Ship the order", Proposal.Status.PENDING);
        Proposal sameWording = proposal(4, "Ship the order", Proposal.Status.PENDING);
        Proposal sameTitleOtherWords = proposal(5, "Ship the order", Proposal.Status.ACCEPTED);
        sameTitleOtherWords.fingerprint = "other";
        Proposal excluded = proposal(6, "Ship the order", Proposal.Status.EXCLUDED);
        Proposal rejected = proposal(7, "Ship the order", Proposal.Status.REJECTED);
        Proposal unrelated = proposal(8, "Something else", Proposal.Status.PENDING);
        Asks.ProposalReview review = Asks.reviewProposal(mine, "Feeds the order", spec, "REQ-009",
                List.of(mine, sameWording, sameTitleOtherWords, excluded, rejected, unrelated));
        assertThat(review.blocking()).containsExactly("duplicates proposal 4: the same wording",
                "conflicts with proposal 5: the same title with different criteria");
        assertThat(review.advisory()).isEmpty();
        assertThat(review.all()).hasSize(2);
    }

    @Test
    void aProposalNamingNothingTheRequestSaysIsFlaggedForScope() {
        Spec spec = spec();
        assertThat(Asks.reviewProposal(proposal(1, "Export reports", Proposal.Status.PENDING), "Shoppers pay by card",
                spec, null, List.of()).advisory())
            .containsExactly("alignment: names nothing the request says - check it is not new scope");
        assertThat(Asks.reviewProposal(proposal(1, "Feeds", Proposal.Status.PENDING), "Feed the cat", spec, null, List.of())
            .advisory()).isEmpty();
        assertThat(Asks.reviewProposal(proposal(1, "Used", Proposal.Status.PENDING), "Uses", spec, null, List.of())
            .advisory()).isNotEmpty();
        assertThat(Asks.reviewProposal(proposal(1, "Anything", Proposal.Status.PENDING), "Do it now", spec, null,
                List.of()).advisory()).isEmpty();
    }

    @Test
    void onlyAProposalWithNothingStructuralOrBlockingPassesWithoutAVote() {
        Asks.ProposalReview clean = new Asks.ProposalReview(List.of(), List.of("advisory"));
        assertThat(Asks.autoAcceptable(List.of(), clean)).isTrue();
        assertThat(Asks.autoAcceptable(List.of("REQ-001: title is missing"), clean)).isFalse();
        assertThat(Asks.autoAcceptable(List.of(), new Asks.ProposalReview(List.of("duplicates"), List.of()))).isFalse();
    }

    @Test
    void lettersAndNumbersOfEveryKindMakeWords() {
        assertThat(Asks.isAlphanumeric('a')).isTrue();
        assertThat(Asks.isAlphanumeric('\u0663')).isTrue();
        assertThat(Asks.isAlphanumeric('\u00B2')).isTrue();
        assertThat(Asks.isAlphanumeric('\u216B')).isTrue();
        assertThat(Asks.isAlphanumeric('-')).isFalse();
    }

    @Test
    void aChildTakesTheRowItsWordingOrItsBareTitleAlreadyHas() {
        Requirement child = child("REQ-002", "ASK-001");
        Requirement ask = ask("ASK-001", Decomposition.Mode.AUTOMATIC);
        Proposal standing = Asks.proposalFrom(child, 1, Proposal.Status.PENDING);
        Proposal other = proposal(2, "Something else", Proposal.Status.PENDING);
        Proposal decided = proposal(3, child.title, Proposal.Status.REJECTED);
        Proposal worded = proposal(4, child.title, Proposal.Status.PENDING);
        worded.story = "A story";
        Proposal criteria = proposal(5, child.title, Proposal.Status.PENDING);
        criteria.acceptanceCriteria = List.of("x");
        Proposal bare = proposal(6, child.title.toUpperCase(), Proposal.Status.PENDING);
        Proposal sameWording = Asks.proposalFrom(child, 7, Proposal.Status.EXCLUDED);
        sameWording.requirement = null;
        ask.proposals = new ArrayList<>(List.of(standing, other, decided, worded, criteria, bare));
        assertThat(Asks.proposalSlot(ask, child)).hasValue(5);
        ask.proposals = new ArrayList<>(List.of(sameWording, bare));
        assertThat(Asks.proposalSlot(ask, child)).hasValue(0);
        ask.proposals = new ArrayList<>(List.of(standing, other));
        assertThat(Asks.proposalSlot(ask, child)).isEmpty();
    }

    @Test
    void aWithdrawnProposalKeepsAReasonOnlyWhenOneIsGiven() {
        Proposal proposal = proposal(1, "Pay", Proposal.Status.ACCEPTED);
        proposal.requirement = "REQ-001";
        assertThat(Asks.withdrawProposal(proposal, Proposal.Status.REJECTED, " ")).isEqualTo("REQ-001");
        assertThat(proposal.reason).isNull();
        Asks.withdrawProposal(proposal, Proposal.Status.EXCLUDED, null);
        assertThat(proposal.reason).isNull();
        assertThat(Asks.detachProposal(proposal, Proposal.Status.PENDING, "REQ-001 was deleted")).isEqualTo("REQ-001");
        assertThat(proposal.requirement).isNull();
        assertThat(proposal.reason).isEqualTo("REQ-001 was deleted");
    }

    @Test
    void aStateMovesOnlyOnAnAskThatRecordsADecomposition() {
        Requirement ask = ask("ASK-001", Decomposition.Mode.INTERACTIVE);
        Asks.setState(ask, Decomposition.State.COMPLETE, null);
        assertThat(ask.decomposition.confirmed).isFalse();
        Asks.setState(ask, Decomposition.State.COMPLETE, true);
        assertThat(ask.decomposition.confirmed).isTrue();
        ask.decomposition = null;
        Asks.setState(ask, Decomposition.State.OPEN, false);
        assertThat(ask.decomposition).isNull();
    }

    @Test
    void anAskIsReadyOnlyWhenEveryChildAndDecisionSaysSo() {
        Requirement ask = ask("ASK-001", Decomposition.Mode.INTERACTIVE);
        Requirement stray = accepted(actionable("REQ-001"), Acceptance.By.USER);
        Requirement unaccepted = child("REQ-005", "ASK-001");
        Requirement reworded = accepted(child("REQ-002", "ASK-001"), Acceptance.By.AUTOMATIC);
        reworded.title = "Changed";
        Requirement approved = accepted(child("REQ-003", "ASK-001"), Acceptance.By.USER);
        ask.derived = new ArrayList<>(List.of("REQ-404", "REQ-001", "REQ-005", "REQ-002", "REQ-003"));
        ask.questions = new ArrayList<>(List.of(question(1, true, null), question(2, true, "yes"), question(3, false, null)));
        ask.proposals = new ArrayList<>(List.of(proposal(1, "Open", Proposal.Status.PENDING),
                proposal(2, "Refused", Proposal.Status.REJECTED), proposal(3, "Taken", Proposal.Status.ACCEPTED)));
        Asks.Readiness readiness = Asks.readiness(ask, spec(ask, stray, unaccepted, reworded, approved));
        assertThat(readiness.ready()).isFalse();
        assertThat(readiness.reasons()).containsExactly("the decomposition is still open",
                "derived requirement REQ-404 is not in the spec",
                "REQ-001 does not name ASK-001 as its parent",
                "REQ-005 is not accepted",
                "REQ-002 was reworded since it was accepted - accept it again",
                "REQ-002 was accepted automatically, and interactive mode needs the user's approval",
                "question 1 is blocking and unanswered: Question 1?",
                "proposal 1 \"Open\" is still pending",
                "proposal 2 \"Refused\" was rejected and neither revised nor excluded",
                "the user has not confirmed the accepted requirements cover the request");
    }

    @Test
    void anAutomaticAskWithEveryChildAcceptedIsReady() {
        Requirement ask = ask("ASK-001", Decomposition.Mode.AUTOMATIC);
        Requirement child = accepted(child("REQ-001", "ASK-001"), Acceptance.By.AUTOMATIC);
        ask.decomposition.state = Decomposition.State.COMPLETE;
        assertThat(Asks.settle(ask, spec(ask, child)).ready()).isTrue();
        assertThat(ask.decomposition.ready).isTrue();
        Requirement confirmed = ask("ASK-002", Decomposition.Mode.INTERACTIVE);
        Requirement approved = accepted(child("REQ-002", "ASK-002"), Acceptance.By.USER);
        Asks.setState(confirmed, Decomposition.State.COMPLETE, true);
        assertThat(Asks.settle(confirmed, spec(confirmed, approved)).ready()).isTrue();
    }

    @Test
    void anAskWithNoDecompositionIsNeverReadyAndSettlesWithoutOne() {
        Requirement ask = ask("ASK-001", Decomposition.Mode.AUTOMATIC);
        ask.decomposition = null;
        assertThat(Asks.settle(ask, spec(ask)).reasons()).containsExactly("ASK-001 has no decomposition recorded");
        assertThat(ask.decomposition).isNull();
    }

    @Test
    void aRewordedChildLosesItsAcceptanceAndItsProposalGoesBackToPending() {
        Requirement ask = ask("ASK-001", Decomposition.Mode.AUTOMATIC);
        Requirement child = accepted(child("REQ-001", "ASK-001"), Acceptance.By.AUTOMATIC);
        assertThat(Asks.invalidate(ask, child)).isFalse();
        child.title = "Changed";
        assertThat(Asks.invalidate(ask, child)).isTrue();
        assertThat(child.acceptance).isNull();
        assertThat(ask.proposals).singleElement().satisfies(p -> {
            assertThat(p.number).isEqualTo(1);
            assertThat(p.status).isEqualTo(Proposal.Status.PENDING);
        });
        assertThat(Asks.invalidate(ask, child)).isFalse();
        Proposal standing = ask.proposals.getFirst();
        standing.status = Proposal.Status.ACCEPTED;
        Asks.accept(child, Acceptance.By.USER);
        child.story = "As a shopper, I want it changed, so that it changes.";
        assertThat(Asks.invalidate(ask, child)).isTrue();
        assertThat(standing.story).isEqualTo(child.story);
        assertThat(standing.status).isEqualTo(Proposal.Status.PENDING);
        assertThat(standing.reason).isEqualTo("reworded after acceptance");
        assertThat(standing.fingerprint).isEqualTo(Fingerprints.of(child));
    }

    @Test
    void aChangedRequestReopensTheDecomposition() {
        Requirement ask = ask("ASK-001", Decomposition.Mode.INTERACTIVE);
        Asks.setState(ask, Decomposition.State.COMPLETE, true);
        assertThat(Asks.reopen(ask, " Shoppers pay for their order by card. ")).isFalse();
        assertThat(Asks.reopen(ask, "Shoppers pay by voucher.")).isTrue();
        assertThat(ask.decomposition.state).isEqualTo(Decomposition.State.OPEN);
        assertThat(ask.decomposition.confirmed).isFalse();
        assertThat(ask.decomposition.fingerprint).isEqualTo(Fingerprints.of("Shoppers pay by voucher."));
        ask.request = null;
        ask.decomposition = null;
        assertThat(Asks.reopen(ask, "Anything")).isTrue();
        assertThat(ask.request).isEqualTo("Anything");
    }
}
