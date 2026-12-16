package com.davidparry.factory.specmcp.tools;

import com.davidparry.factory.specmcp.catalog.Acceptance;
import com.davidparry.factory.specmcp.catalog.Proposal;
import com.davidparry.factory.specmcp.catalog.Question;
import com.davidparry.factory.specmcp.catalog.Requirement;
import com.davidparry.factory.specmcp.catalog.SpecException;
import com.davidparry.factory.specmcp.catalog.Words;
import com.davidparry.factory.specmcp.rules.Asks;
import com.davidparry.factory.specmcp.rules.Ids;

/**
 * One ask being worked on inside a {@link CatalogEdit}: a working copy of the ask, the file its children
 * land in, and the moves on its proposals that touch the derived requirements as well. {@link #settle()}
 * puts the working copy back.
 */
final class AskEdit {

    final CatalogEdit edit;

    final Requirement ask;

    final String file;

    /** Work on {@code askId}, which the caller has checked is an ask. */
    AskEdit(CatalogEdit edit, String askId) {
        this.edit = edit;
        this.ask = edit.require(askId);
        this.file = edit.fileOf(askId);
    }

    /** The proposal numbered {@code number}, refused when the ask has none. */
    Proposal proposal(long number) {
        return this.ask.proposals.stream().filter(p -> p.number == number).findFirst()
            .orElseThrow(() -> new SpecException(this.ask.id + " has no proposal " + number + "."));
    }

    /** The number of the proposal {@code requirement} stands for, or null. */
    Long proposalStandingFor(String requirement) {
        return this.ask.proposals.stream().filter(p -> requirement.equals(p.requirement)).map(p -> p.number)
            .findFirst().orElse(null);
    }

    /**
     * {@code by} accepts proposal {@code number}: the requirement standing for it takes its wording, or a new
     * one is written under the next free id of the ask's file. Returns the requirement's id.
     */
    String accept(long number, Acceptance.By by) {
        Proposal proposal = proposal(number);
        Requirement standing = proposal.requirement == null ? null : this.edit.get(proposal.requirement);
        String id;
        if (standing != null) {
            Requirement existing = standing.copy();
            Asks.takeWording(existing, proposal);
            existing.parent = this.ask.id;
            existing.type = Requirement.ACTIONABLE;
            Asks.accept(existing, by);
            id = existing.id;
            this.edit.put(existing);
        }
        else {
            id = Ids.nextId(this.edit.catalog(), this.file);
            Requirement child = Asks.requirementFrom(proposal, id, this.ask.id);
            Asks.accept(child, by);
            this.edit.insert(this.file, child);
        }
        proposal.status = Proposal.Status.ACCEPTED;
        proposal.requirement = id;
        proposal.reason = null;
        if (!this.ask.derived.contains(id)) {
            this.ask.derived.add(id);
        }
        return id;
    }

    /** Reject or exclude proposal {@code number}; a requirement standing for it is no longer accepted. */
    void withdraw(long number, Proposal.Status status, String reason) {
        String child = Asks.withdrawProposal(proposal(number), status, reason);
        if (child != null) {
            this.edit.clearAcceptance(child);
        }
    }

    /**
     * The requirement proposal {@code number} names is gone or has left the ask: the proposal stops naming it,
     * and its acceptance, when it is still in the catalog, no longer holds.
     */
    void detach(long number, Proposal.Status status, String reason) {
        this.edit.clearAcceptance(Asks.detachProposal(proposal(number), status, reason));
    }

    /** Record the answer to question {@code number}; a blank answer leaves it open. */
    void answer(long number, String answer) {
        Question question = this.ask.questions.stream().filter(q -> q.number == number).findFirst()
            .orElseThrow(() -> new SpecException(this.ask.id + " has no question " + number + "."));
        String words = Words.trim(answer);
        question.answer = words.isEmpty() ? null : words;
    }

    /** Settle the working copy against its children and put it back. */
    Asks.Readiness settle() {
        Asks.Readiness readiness = Asks.settle(this.ask, this.edit.merged());
        this.edit.put(this.ask);
        return readiness;
    }
}
