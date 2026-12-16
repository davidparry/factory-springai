package com.davidparry.factory.specmcp.rules;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.OptionalInt;
import java.util.Set;
import java.util.stream.IntStream;

import com.davidparry.factory.specmcp.catalog.Acceptance;
import com.davidparry.factory.specmcp.catalog.Decomposition;
import com.davidparry.factory.specmcp.catalog.Proposal;
import com.davidparry.factory.specmcp.catalog.Question;
import com.davidparry.factory.specmcp.catalog.Requirement;
import com.davidparry.factory.specmcp.catalog.Spec;
import com.davidparry.factory.specmcp.catalog.Words;

/**
 * The rules that connect an ask to the requirements derived from it, all deterministic: the review a
 * proposal gets before it may be accepted without a vote, the readiness an ask derives from its children,
 * and what a changed wording withdraws. What a request means, how to split it and whether a split covers
 * it, is the caller's judgment and the user's; these rules record those decisions and never make them.
 */
public final class Asks {

    private static final int TITLE_MAX = 72;

    private static final Set<String> STOP_WORDS = Set.of("about", "after", "also", "been", "before", "being",
            "between", "called", "could", "does", "each", "every", "from", "given", "have", "into", "more", "must",
            "only", "other", "result", "returns", "same", "should", "that", "their", "then", "there", "these", "this",
            "those", "through", "under", "user", "want", "when", "which", "while", "will", "with", "would");

    private Asks() {
    }

    /** Whether an ask is ready for implementation, and when it is not, every reason why. */
    public record Readiness(boolean ready, List<String> reasons) {
    }

    /**
     * The findings on one proposal the rules can establish without reading for meaning. The blocking ones
     * keep it from automatic acceptance; the advisory ones travel with it.
     */
    public record ProposalReview(List<String> blocking, List<String> advisory) {

        /** Every finding, the blocking ones first. */
        public List<String> all() {
            List<String> all = new ArrayList<>(this.blocking);
            all.addAll(this.advisory);
            return all;
        }
    }

    /**
     * A new ask preserving {@code request}, worded from the text so it passes every rule an actionable
     * requirement does: the title is the request's first clause, the story names the request, and the
     * criteria follow from the children.
     */
    public static Requirement newAsk(String id, String request, Decomposition.Mode mode) {
        String words = Words.trim(request);
        Requirement ask = new Requirement();
        ask.id = id;
        ask.title = titleFromRequest(words);
        ask.status = "pending";
        ask.story = storyFromRequest(words);
        ask.type = Requirement.ASK;
        ask.request = words;
        ask.decomposition = new Decomposition();
        ask.decomposition.mode = mode;
        ask.decomposition.fingerprint = Fingerprints.of(words);
        ask.acceptanceCriteria = askCriteria(ask, List.of());
        return ask;
    }

    /**
     * The request's first sentence or clause as a title, capitalised and cut at a word boundary. List
     * markers are not words, so an enumerated request is titled by its first item.
     */
    public static String titleFromRequest(String request) {
        String clause = request;
        for (String part : request.split("[.;\n:]", -1)) {
            String trimmed = Words.trim(part);
            if (!isMarker(trimmed)) {
                clause = trimmed;
                break;
            }
        }
        int start = 0;
        while (start < clause.length() && isLeadingMarker(clause.charAt(start))) {
            start++;
        }
        clause = Words.trimEnd(clause.substring(start), ",");
        StringBuilder title = new StringBuilder();
        for (String word : Words.split(clause)) {
            if (!title.isEmpty() && Words.bytes(title.toString()) + 1 + Words.bytes(word) > TITLE_MAX) {
                break;
            }
            if (!title.isEmpty()) {
                title.append(' ');
            }
            title.append(word);
        }
        if (title.isEmpty()) {
            return "";
        }
        int first = title.codePointAt(0);
        return new String(Character.toChars(first)).toUpperCase(java.util.Locale.ROOT)
                + title.substring(Character.charCount(first));
    }

    private static boolean isMarker(String part) {
        return part.codePoints().allMatch(c -> (c >= '0' && c <= '9') || c == ')' || c == '-' || c == '*'
                || c == '(' || c == ' ');
    }

    private static boolean isLeadingMarker(char c) {
        return (c >= '0' && c <= '9') || c == ')' || c == '-' || c == '*' || c == ' ';
    }

    /** The story an ask carries: it names the request and what delivering it means. */
    public static String storyFromRequest(String request) {
        return "As a requester, I want \"" + Words.trimEnd(request, ". ")
                + "\" so that every requirement derived from it is delivered.";
    }

    /**
     * An ask's criteria, derived from its accepted children so they cannot disagree with them: one per
     * child, and the refusal every ask holds to while a child is still pending.
     */
    public static List<String> askCriteria(Requirement ask, List<Requirement> children) {
        List<String> criteria = new ArrayList<>();
        for (Requirement child : children) {
            criteria.add("Given the ask " + ask.id + ", when " + child.id + " \"" + child.title
                    + "\" is implemented, then the derived requirement " + child.id
                    + " has the status \"implemented\"");
        }
        criteria.add("Given the ask " + ask.id + " with a derived requirement still pending, when spec "
                + "mark-implemented " + ask.id + " runs, then it is refused with \"is still pending\"");
        return criteria;
    }

    /**
     * Review {@code proposal} against the requirements already in {@code spec}, other than the one it may
     * become, and the other proposals of the same ask.
     */
    public static ProposalReview reviewProposal(Proposal proposal, String request, Spec spec, String ownId,
            List<Proposal> siblings) {
        List<String> blocking = new ArrayList<>();
        List<String> advisory = new ArrayList<>();
        String title = normalize(proposal.title);
        for (Requirement existing : spec.requirements) {
            if (existing.id.equals(ownId) || existing.isAsk()) {
                continue;
            }
            if (normalize(existing.title).equals(title)) {
                blocking.add("duplicates " + existing.id + ": the same title");
                continue;
            }
            existing.acceptanceCriteria.stream()
                .filter(e -> proposal.acceptanceCriteria.stream().anyMatch(c -> normalize(c).equals(normalize(e))))
                .findFirst()
                .ifPresent(criterion -> blocking
                    .add("duplicates " + existing.id + ": shares the criterion \"" + criterion + "\""));
        }
        for (Proposal sibling : siblings) {
            if (sibling.number == proposal.number || sibling.status == Proposal.Status.EXCLUDED
                    || sibling.status == Proposal.Status.REJECTED) {
                continue;
            }
            if (sibling.fingerprint.equals(proposal.fingerprint)) {
                blocking.add("duplicates proposal " + sibling.number + ": the same wording");
            }
            else if (normalize(sibling.title).equals(title)) {
                blocking.add("conflicts with proposal " + sibling.number + ": the same title with different criteria");
            }
        }
        if (!sharesAContentWord(proposal, request)) {
            advisory.add("alignment: names nothing the request says - check it is not new scope");
        }
        return new ProposalReview(blocking, advisory);
    }

    /** Whether a proposal may be accepted without a vote: nothing structural and nothing blocking. */
    public static boolean autoAcceptable(List<String> structural, ProposalReview review) {
        return structural.isEmpty() && review.blocking().isEmpty();
    }

    private static boolean sharesAContentWord(Proposal proposal, String request) {
        List<String> known = contentWords(request);
        if (known.isEmpty()) {
            return true;
        }
        StringBuilder text = new StringBuilder(proposal.title).append(' ').append(proposal.story);
        proposal.acceptanceCriteria.forEach(criterion -> text.append(' ').append(criterion));
        return contentWords(text.toString()).stream()
            .anyMatch(word -> known.stream().anyMatch(k -> k.equals(word) || stem(k).equals(stem(word))));
    }

    private static List<String> contentWords(String text) {
        List<String> words = new ArrayList<>();
        int start = 0;
        int i = 0;
        while (i <= text.length()) {
            int c = i < text.length() ? text.codePointAt(i) : -1;
            if (c < 0 || !isAlphanumeric(c)) {
                String word = text.substring(start, i);
                if (Words.bytes(word) > 3) {
                    String lower = Words.lower(word);
                    if (!STOP_WORDS.contains(lower)) {
                        words.add(lower);
                    }
                }
                i += c < 0 ? 1 : Character.charCount(c);
                start = i;
            }
            else {
                i += Character.charCount(c);
            }
        }
        return words;
    }

    /**
     * Whether {@code c} is a letter or a number of any kind, the way the rules split words. Letter numbers
     * such as Roman numerals are alphabetic already.
     */
    static boolean isAlphanumeric(int c) {
        int type = Character.getType(c);
        return Character.isAlphabetic(c) || type == Character.DECIMAL_DIGIT_NUMBER || type == Character.OTHER_NUMBER;
    }

    private static String stem(String word) {
        for (String suffix : List.of("ing", "ed", "es", "s")) {
            if (word.endsWith(suffix)) {
                String stemmed = word.substring(0, word.length() - suffix.length());
                if (Words.bytes(stemmed) >= 3) {
                    return stemmed;
                }
            }
        }
        return word;
    }

    private static String normalize(String text) {
        return Words.trimEnd(Words.lower(Words.collapse(text)), ".");
    }

    /** Whether two wordings read the same once whitespace, case and a closing period are set aside. */
    public static boolean sameWording(String a, String b) {
        return normalize(a).equals(normalize(b));
    }

    /** {@code proposal} as the requirement it becomes once accepted. */
    public static Requirement requirementFrom(Proposal proposal, String id, String parent) {
        Requirement requirement = new Requirement();
        requirement.id = id;
        requirement.title = proposal.title;
        requirement.status = "pending";
        requirement.story = proposal.story;
        requirement.acceptanceCriteria = new ArrayList<>(proposal.acceptanceCriteria);
        requirement.type = Requirement.ACTIONABLE;
        requirement.parent = parent;
        return requirement;
    }

    /** {@code requirement} as a proposal: how a hand-drafted child, or a reworded one, is recorded on its ask. */
    public static Proposal proposalFrom(Requirement requirement, long number, Proposal.Status status) {
        Proposal proposal = new Proposal();
        proposal.number = number;
        proposal.title = requirement.title;
        proposal.story = requirement.story;
        proposal.acceptanceCriteria = new ArrayList<>(requirement.acceptanceCriteria);
        proposal.fingerprint = Fingerprints.of(requirement);
        proposal.status = status;
        proposal.requirement = requirement.id;
        return proposal;
    }

    /**
     * The row a child placed under {@code ask} takes among its proposals, when one is there for it: the row
     * with the same wording, or a pending bare title this child now words. Empty means it joins as new.
     */
    public static OptionalInt proposalSlot(Requirement ask, Requirement child) {
        String wording = Fingerprints.of(child);
        return IntStream.range(0, ask.proposals.size()).filter(index -> {
            Proposal p = ask.proposals.get(index);
            return p.requirement == null && (p.fingerprint.equals(wording) || (p.status == Proposal.Status.PENDING
                    && p.story.isEmpty() && p.acceptanceCriteria.isEmpty() && sameWording(p.title, child.title)));
        }).findFirst();
    }

    /**
     * {@code proposal} takes {@code status} with the reason given, a blank one recorded as none. Returns the
     * id of the requirement that stood for it, whose acceptance no longer holds, or null.
     */
    public static String withdrawProposal(Proposal proposal, Proposal.Status status, String reason) {
        proposal.status = status;
        proposal.reason = reason == null || Words.isBlank(reason) ? null : reason;
        return proposal.requirement;
    }

    /** The requirement standing for {@code proposal} is gone: the proposal no longer names it. */
    public static String detachProposal(Proposal proposal, Proposal.Status status, String reason) {
        String stoodFor = withdrawProposal(proposal, status, reason);
        proposal.requirement = null;
        return stoodFor;
    }

    /** {@code child} takes the wording of {@code proposal}; any acceptance it had was of other words. */
    public static void takeWording(Requirement child, Proposal proposal) {
        child.title = proposal.title;
        child.story = proposal.story;
        child.acceptanceCriteria = new ArrayList<>(proposal.acceptanceCriteria);
        child.acceptance = null;
    }

    /** {@code by} accepts {@code requirement} as it is worded now. */
    public static void accept(Requirement requirement, Acceptance.By by) {
        requirement.acceptance = new Acceptance(by, Fingerprints.of(requirement));
    }

    /** Move the decomposition of {@code ask} to {@code state}, recording the confirmation when one is given. */
    public static void setState(Requirement ask, Decomposition.State state, Boolean confirmed) {
        if (ask.decomposition != null) {
            ask.decomposition.state = state;
            if (confirmed != null) {
                ask.decomposition.confirmed = confirmed;
            }
        }
    }

    /**
     * Whether {@code ask} is ready for implementation: its decomposition is complete; every derived
     * requirement exists, names it as parent and carries an acceptance of its current wording, a user's in
     * interactive mode; no blocking question is unanswered; no proposal is pending or rejected; and in
     * interactive mode the user confirmed the coverage. Status is not read.
     */
    public static Readiness readiness(Requirement ask, Spec spec) {
        Decomposition decomposition = ask.decomposition;
        if (decomposition == null) {
            return new Readiness(false, List.of(ask.id + " has no decomposition recorded"));
        }
        List<String> reasons = new ArrayList<>();
        if (decomposition.state != Decomposition.State.COMPLETE) {
            reasons.add("the decomposition is still open");
        }
        if (ask.derived.isEmpty()) {
            reasons.add("no derived requirement has been accepted");
        }
        for (String id : ask.derived) {
            Requirement child = spec.requirements.stream().filter(r -> r.id.equals(id)).findFirst().orElse(null);
            if (child == null) {
                reasons.add("derived requirement " + id + " is not in the spec");
                continue;
            }
            if (!ask.id.equals(child.parent)) {
                reasons.add(id + " does not name " + ask.id + " as its parent");
            }
            if (child.acceptance == null) {
                reasons.add(id + " is not accepted");
                continue;
            }
            if (!child.acceptance.wording().equals(Fingerprints.of(child))) {
                reasons.add(id + " was reworded since it was accepted - accept it again");
            }
            if (decomposition.mode == Decomposition.Mode.INTERACTIVE && child.acceptance.by() != Acceptance.By.USER) {
                reasons.add(id + " was accepted automatically, and interactive mode needs the user's approval");
            }
        }
        for (Question question : ask.questions) {
            if (question.blocking && question.answer == null) {
                reasons.add("question " + question.number + " is blocking and unanswered: " + question.text);
            }
        }
        for (Proposal proposal : ask.proposals) {
            if (proposal.status == Proposal.Status.PENDING) {
                reasons.add("proposal " + proposal.number + " \"" + proposal.title + "\" is still pending");
            }
            else if (proposal.status == Proposal.Status.REJECTED) {
                reasons.add("proposal " + proposal.number + " \"" + proposal.title
                        + "\" was rejected and neither revised nor excluded");
            }
        }
        if (decomposition.mode == Decomposition.Mode.INTERACTIVE && !decomposition.confirmed) {
            reasons.add("the user has not confirmed the accepted requirements cover the request");
        }
        return new Readiness(reasons.isEmpty(), reasons);
    }

    /**
     * Bring {@code ask} into line with its children in {@code spec}: {@code derived} lists every requirement
     * naming it as parent, in the order they appear, its criteria follow them, and {@code ready} is
     * recomputed. Returns the readiness.
     */
    public static Readiness settle(Requirement ask, Spec spec) {
        List<Requirement> children = spec.requirements.stream().filter(r -> ask.id.equals(r.parent)).toList();
        List<String> derived = new ArrayList<>(
                ask.derived.stream().filter(id -> children.stream().anyMatch(c -> c.id.equals(id))).toList());
        for (Requirement child : children) {
            if (!derived.contains(child.id)) {
                derived.add(child.id);
            }
        }
        ask.derived = derived;
        List<Requirement> accepted = ask.derived.stream()
            .map(id -> children.stream().filter(c -> c.id.equals(id)).findFirst().orElseThrow())
            .toList();
        ask.acceptanceCriteria = askCriteria(ask, accepted);
        Readiness readiness = readiness(ask, spec);
        if (ask.decomposition != null) {
            ask.decomposition.ready = readiness.ready();
        }
        return readiness;
    }

    /**
     * The wording of {@code child} changed in meaning: its acceptance no longer stands, and the proposal
     * that became it goes back to pending under the new wording. Returns whether anything was withdrawn.
     */
    public static boolean invalidate(Requirement ask, Requirement child) {
        String current = Fingerprints.of(child);
        if (child.acceptance == null || child.acceptance.wording().equals(current)) {
            return false;
        }
        child.acceptance = null;
        Proposal standing = ask.proposals.stream().filter(p -> child.id.equals(p.requirement)).findFirst()
            .orElse(null);
        if (standing == null) {
            ask.proposals.add(proposalFrom(child, nextProposalNumber(ask), Proposal.Status.PENDING));
            return true;
        }
        standing.title = child.title;
        standing.story = child.story;
        standing.acceptanceCriteria = new ArrayList<>(child.acceptanceCriteria);
        standing.fingerprint = current;
        standing.status = Proposal.Status.PENDING;
        standing.reason = "reworded after acceptance";
        return true;
    }

    /** One past the highest proposal number on {@code ask}. */
    public static long nextProposalNumber(Requirement ask) {
        return ask.proposals.stream().mapToLong(p -> p.number).max().orElse(0) + 1;
    }

    /**
     * The request of {@code ask} changed in meaning: the decomposition reopens and any confirmation is
     * withdrawn, while the children and their acceptances stand. Returns whether it changed.
     */
    public static boolean reopen(Requirement ask, String request) {
        String words = Words.trim(request);
        if (ask.request != null && Objects.equals(Words.trim(ask.request), words)) {
            return false;
        }
        ask.request = words;
        if (ask.decomposition != null) {
            ask.decomposition.state = Decomposition.State.OPEN;
            ask.decomposition.confirmed = false;
            ask.decomposition.fingerprint = Fingerprints.of(words);
        }
        return true;
    }
}
