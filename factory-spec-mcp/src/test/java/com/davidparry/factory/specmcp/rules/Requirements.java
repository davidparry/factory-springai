package com.davidparry.factory.specmcp.rules;

import java.util.ArrayList;
import java.util.List;

import com.davidparry.factory.specmcp.catalog.Acceptance;
import com.davidparry.factory.specmcp.catalog.Decomposition;
import com.davidparry.factory.specmcp.catalog.Proposal;
import com.davidparry.factory.specmcp.catalog.Question;
import com.davidparry.factory.specmcp.catalog.Requirement;
import com.davidparry.factory.specmcp.catalog.Spec;

/** Requirements, asks, proposals and questions for the rules' tests, worded to pass unless a test changes them. */
final class Requirements {

    static final String STORY = "As a shopper, I want to pay by card, so that my order ships.";

    static final String CRITERION = "Given a cart, when I pay, then the order is \"paid\"";

    private Requirements() {
    }

    static Requirement actionable(String id) {
        Requirement requirement = new Requirement();
        requirement.id = id;
        requirement.title = "Title of " + id;
        requirement.status = "pending";
        requirement.story = STORY;
        requirement.acceptanceCriteria = new ArrayList<>(List.of(CRITERION + " for " + id));
        return requirement;
    }

    static Requirement child(String id, String parent) {
        Requirement child = actionable(id);
        child.type = Requirement.ACTIONABLE;
        child.parent = parent;
        return child;
    }

    static Requirement accepted(Requirement child, Acceptance.By by) {
        Asks.accept(child, by);
        return child;
    }

    static Requirement ask(String id, Decomposition.Mode mode) {
        return Asks.newAsk(id, "Shoppers pay for their order by card.", mode);
    }

    static Proposal proposal(long number, String title, Proposal.Status status) {
        Proposal proposal = new Proposal();
        proposal.number = number;
        proposal.title = title;
        proposal.fingerprint = Fingerprints.wording(title, "", List.of());
        proposal.status = status;
        return proposal;
    }

    static Question question(long number, boolean blocking, String answer) {
        Question question = new Question();
        question.number = number;
        question.text = "Question " + number + "?";
        question.blocking = blocking;
        question.answer = answer;
        return question;
    }

    static Spec spec(Requirement... requirements) {
        Spec spec = new Spec();
        spec.project = "shop";
        spec.requirements = new ArrayList<>(List.of(requirements));
        return spec;
    }
}
