package com.davidparry.factory.specmcp.tools;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;

import com.davidparry.factory.specmcp.catalog.Acceptance;
import com.davidparry.factory.specmcp.catalog.CatalogFiles;
import com.davidparry.factory.specmcp.catalog.Decomposition;
import com.davidparry.factory.specmcp.catalog.Proposal;
import com.davidparry.factory.specmcp.catalog.Question;
import com.davidparry.factory.specmcp.catalog.Requirement;
import com.davidparry.factory.specmcp.catalog.Spec;
import com.davidparry.factory.specmcp.catalog.SpecCatalog;
import com.davidparry.factory.specmcp.catalog.SpecException;
import com.davidparry.factory.specmcp.catalog.SpecJson;
import com.davidparry.factory.specmcp.catalog.TddPhase;
import com.davidparry.factory.specmcp.catalog.Words;
import com.davidparry.factory.specmcp.features.FeatureSummary;
import com.davidparry.factory.specmcp.features.ProjectFeatures;
import com.davidparry.factory.specmcp.rules.Asks;
import com.davidparry.factory.specmcp.rules.Ids;
import com.davidparry.factory.specmcp.rules.Refiner;
import com.davidparry.factory.specmcp.rules.Validator;

/**
 * The tools that change the catalog. Each reads the catalog fresh, refuses a write that would leave it
 * structurally invalid, settles every ask the change touches, and writes back exactly the files that
 * changed. Wording findings do not block a write; they are reported for a reword.
 */
final class SpecWrites {

    private static final String EMPTY_SPEC = "{\n  \"requirements\": []\n}\n";

    private final Path root;

    private final CatalogFiles files;

    private final ProjectFeatures features;

    private final Validator validator;

    SpecWrites(Path root, CatalogFiles files, ProjectFeatures features) {
        this.root = root;
        this.files = files;
        this.features = features;
        this.validator = new Validator(features);
    }

    /** The refusal every lookup by id shares. */
    static SpecException unknownId(String id) {
        return new SpecException("No requirement with id '" + id + "'. Call spec list to see valid ids.");
    }

    private static SpecException askCriteriaAreDerived(String what) {
        return new SpecException("The acceptance criteria of " + what + " are derived from its accepted requirements "
                + "and cannot be set directly. Accept, revise, or add derived requirements instead.");
    }

    // ---------------------------------------------------------------- requirement_create

    /** An actionable requirement, an ask preserving a request, or a child of the {@code parent} ask. */
    Map<String, Object> create(Arguments arguments) {
        Acceptance.By by = arguments.by();
        String title = Objects.requireNonNullElse(arguments.text("title"), "");
        String story = Objects.requireNonNullElse(arguments.text("story"), "");
        List<String> criteria = arguments.texts("acceptance_criteria");
        String request = arguments.text("request");
        String parent = arguments.text("parent");
        SpecCatalog catalog = this.files.load();
        String target = targetFile(catalog, arguments.text("file"));
        if (request != null && parent != null) {
            throw new SpecException("An ask preserves a request and derives requirements; it does not have a parent "
                    + "of its own. Give --request or --parent, not both.");
        }
        Requirement candidate;
        if (request != null) {
            String words = Words.trim(request);
            if (words.isEmpty()) {
                throw new SpecException("An ask needs the request it preserves - give --request the words.");
            }
            if (!criteria.isEmpty()) {
                throw askCriteriaAreDerived("the new ask");
            }
            candidate = Asks.newAsk(Ids.nextAskId(catalog.merged().requirements), words, Decomposition.Mode.AUTOMATIC);
            if (!Words.isBlank(title)) {
                candidate.title = title;
            }
            if (!Words.isBlank(story)) {
                candidate.story = story;
            }
        }
        else {
            candidate = new Requirement();
            candidate.id = Ids.nextId(catalog, target);
            candidate.title = title;
            candidate.status = "pending";
            candidate.story = story;
            candidate.acceptanceCriteria = new ArrayList<>(criteria);
            candidate.type = parent == null ? null : Requirement.ACTIONABLE;
            candidate.parent = parent;
        }
        return stage(catalog, target, candidate, false, null,
                parent == null ? null : Objects.requireNonNullElse(by, Acceptance.By.AUTOMATIC));
    }

    private static String targetFile(SpecCatalog catalog, String file) {
        if (file == null) {
            return catalog.root().path();
        }
        String relative = CatalogFiles.catalogRelative(file);
        if (catalog.file(relative).isEmpty()) {
            throw new SpecException(file + " is not part of the spec catalog. Include it with spec include add " + file
                    + ", then draft into it.");
        }
        return relative;
    }

    // ---------------------------------------------------------------- requirement_reword and requirement_update

    /** A new title, story or criteria for one requirement, keeping its id, status and files. */
    Map<String, Object> reword(Arguments arguments) {
        return update(arguments.required("id"), arguments.text("title"), arguments.text("story"),
                arguments.texts("acceptance_criteria"), null, null, false, null);
    }

    /** One requirement changed in place, its parent link included. */
    Map<String, Object> update(Arguments arguments) {
        Acceptance.By by = arguments.by();
        return update(arguments.required("id"), arguments.text("title"), arguments.text("story"),
                arguments.texts("acceptance_criteria"), arguments.text("request"), arguments.text("parent"),
                arguments.flag("unlink"), by);
    }

    private Map<String, Object> update(String id, String title, String story, List<String> criteria, String request,
            String parent, boolean unlink, Acceptance.By by) {
        SpecCatalog catalog = this.files.load();
        Requirement candidate = catalog.merged().requirements.stream().filter(r -> r.id.equals(id)).findFirst()
            .orElseThrow(() -> unknownId(id));
        String formerParent = candidate.parent;
        if (request != null) {
            if (!candidate.isAsk()) {
                throw new SpecException(id + " is an actionable requirement and keeps no request; only an ask does. "
                        + "Reword it with --title, --story, or --criterion instead.");
            }
            if (Words.isBlank(request)) {
                throw new SpecException(id + " must keep its request text - give --request the new words.");
            }
            if (Asks.reopen(candidate, request)) {
                if (title == null) {
                    candidate.title = Asks.titleFromRequest(Words.trim(request));
                }
                if (story == null) {
                    candidate.story = Asks.storyFromRequest(Words.trim(request));
                }
            }
        }
        if (title != null) {
            candidate.title = title;
        }
        if (story != null) {
            candidate.story = story;
        }
        if (!criteria.isEmpty()) {
            if (candidate.isAsk()) {
                throw askCriteriaAreDerived(id);
            }
            candidate.acceptanceCriteria = new ArrayList<>(criteria);
        }
        if (unlink && parent != null) {
            throw new SpecException("Give --parent or --unlink, not both.");
        }
        if (unlink) {
            candidate.parent = null;
        }
        if (parent != null) {
            if (candidate.isAsk()) {
                throw new SpecException(id + " is an ask, and asks derive requirements rather than hang under one.");
            }
            candidate.parent = parent;
            candidate.type = Requirement.ACTIONABLE;
        }
        String target = catalog.sourceOf(id).orElseThrow();
        Acceptance.By linkedBy = Objects.equals(candidate.parent, formerParent) ? null
                : Objects.requireNonNullElse(by, Acceptance.By.AUTOMATIC);
        return stage(catalog, target, candidate, true, formerParent, linkedBy);
    }

    // ---------------------------------------------------------------- staging

    /**
     * Put {@code candidate} into {@code target} once structural validation passes, settle the asks it
     * touches, and write every file that changed. {@code by} names who accepts a child newly placed under its
     * ask; null records no acceptance.
     */
    private Map<String, Object> stage(SpecCatalog catalog, String target, Requirement candidate, boolean replace,
            String formerParent, Acceptance.By by) {
        String id = candidate.id;
        Spec merged = catalog.merged();
        List<String> structural = structuralFindings(merged, candidate);
        if (!structural.isEmpty()) {
            throw new SpecException(String.join(" ", structural));
        }
        List<String> advisory = Refiner.review(candidate);
        String warning = duplicateWarning(merged, candidate);
        CatalogEdit edit = new CatalogEdit(catalog);
        if (replace) {
            edit.put(candidate);
        }
        else {
            edit.insert(target, candidate);
        }
        String note = null;
        if (candidate.isAsk()) {
            edit.settleAsk(id);
        }
        else {
            note = syncParent(edit, id, formerParent, by);
        }
        write(edit);
        String nextStep;
        if (!advisory.isEmpty()) {
            nextStep = "Wrote " + id + " with refine findings. Run spec reword " + id + " to address them.";
        }
        else if (candidate.isAsk()) {
            nextStep = "Break " + id + " into requirements with spec draft " + id + ", or record decisions on it with "
                    + "spec decide " + id + ".";
        }
        else {
            nextStep = "Add the @" + id + " scenario with spec scenario add.";
        }
        if (note != null) {
            nextStep = note + " " + nextStep;
        }
        if (warning != null) {
            nextStep = warning + " " + nextStep;
        }
        Map<String, Object> report = new LinkedHashMap<>();
        report.put("id", id);
        report.put("title", candidate.title);
        report.put("written", true);
        if (!advisory.isEmpty()) {
            report.put("findings", advisory);
        }
        report.put("nextStep", Replies.worded(nextStep));
        return report;
    }

    /**
     * The validator's issues with {@code candidate}, read off the spec as the write will leave it: the
     * candidate in place and the asks it touches settled against it.
     */
    private List<String> structuralFindings(Spec spec, Requirement candidate) {
        Spec view = spec.copy();
        CatalogEdit.replace(view, candidate);
        List<String> asks = new ArrayList<>();
        if (candidate.isAsk()) {
            asks.add(candidate.id);
        }
        if (candidate.parent != null) {
            asks.add(candidate.parent);
        }
        for (String askId : asks) {
            Spec before = view.copy();
            view.requirements.stream().filter(r -> r.id.equals(askId)).findFirst()
                .ifPresent(ask -> Asks.settle(ask, before));
        }
        String prefix = candidate.id + ":";
        return this.validator.validate(view).stream().filter(issue -> issue.startsWith(prefix)).toList();
    }

    private static String duplicateWarning(Spec spec, Requirement candidate) {
        return spec.requirements.stream()
            .filter(existing -> !existing.id.equals(candidate.id)
                    && (Words.equalsIgnoreAsciiCase(existing.title, candidate.title)
                            || existing.acceptanceCriteria.stream().anyMatch(candidate.acceptanceCriteria::contains)))
            .findFirst()
            .map(existing -> "Warning: " + candidate.id + " looks similar to " + existing.id + " (" + existing.title
                    + "). ")
            .orElse(null);
    }

    /**
     * Bring a child's ask up to date after the child was written: a child newly placed under an ask joins its
     * proposals, accepted by {@code by} when someone is named; a child reworded in meaning loses the
     * acceptance it had; an ask the child left is settled without it. Returns a note, or null.
     */
    private String syncParent(CatalogEdit edit, String childId, String formerParent, Acceptance.By by) {
        Requirement child = edit.require(childId);
        if (formerParent != null && !formerParent.equals(child.parent) && edit.get(formerParent) != null
                && edit.get(formerParent).isAsk()) {
            AskEdit left = new AskEdit(edit, formerParent);
            Long number = left.proposalStandingFor(childId);
            if (number != null) {
                left.detach(number, Proposal.Status.EXCLUDED, childId + " was unlinked from " + formerParent);
            }
            left.settle();
            child = edit.require(childId);
        }
        if (child.parent == null) {
            return null;
        }
        String parent = child.parent;
        AskEdit work = new AskEdit(edit, parent);
        String note;
        if (work.proposalStandingFor(childId) != null) {
            note = Asks.invalidate(work.ask, child) ? childId + " was reworded since it was accepted, so its acceptance "
                    + "is withdrawn and " + parent + " is not ready until it is accepted again (spec decide " + parent
                    + ")." : null;
        }
        else {
            OptionalInt slot = Asks.proposalSlot(work.ask, child);
            long number = slot.isPresent() ? work.ask.proposals.get(slot.getAsInt()).number
                    : Asks.nextProposalNumber(work.ask);
            Proposal proposal = Asks.proposalFrom(child, number, Proposal.Status.PENDING);
            List<Proposal> others = work.ask.proposals.stream().filter(p -> p.number != number).toList();
            Asks.ProposalReview review = Asks.reviewProposal(proposal,
                    Objects.requireNonNullElse(work.ask.request, ""), edit.merged(), childId, others);
            proposal.findings = review.all();
            note = null;
            if (by != null && (by == Acceptance.By.USER || review.blocking().isEmpty())) {
                proposal.status = Proposal.Status.ACCEPTED;
                Asks.accept(child, by);
            }
            else {
                child.acceptance = null;
                if (by != null) {
                    note = childId + " is linked to " + parent + " but not accepted: "
                            + String.join("; ", review.blocking()) + ". Decide on it with spec decide " + parent + ".";
                }
            }
            if (slot.isPresent()) {
                work.ask.proposals.set(slot.getAsInt(), proposal);
            }
            else {
                work.ask.proposals.add(proposal);
            }
        }
        edit.put(child);
        work.settle();
        return note;
    }

    // ---------------------------------------------------------------- requirement_delete

    /** Remove a requirement, an ask's children with it when {@code cascade} says so. */
    Map<String, Object> delete(Arguments arguments) {
        String id = arguments.required("id");
        boolean cascade = arguments.flag("cascade");
        CatalogEdit edit = new CatalogEdit(this.files.load());
        Requirement requirement = edit.require(id);
        List<String> removed = new ArrayList<>(List.of(id));
        if (requirement.isAsk()) {
            List<String> children = edit.merged().requirements.stream().filter(r -> id.equals(r.parent))
                .map(r -> r.id).toList();
            if (!children.isEmpty() && !cascade) {
                throw new SpecException(id + " derives " + String.join(", ", children) + ". Delete them first, unlink "
                        + "them with spec unlink <id>, or pass --cascade to remove them with the ask.");
            }
            removed.addAll(children);
        }
        removed.forEach(edit::remove);
        String parent = requirement.parent != null && edit.get(requirement.parent) != null ? requirement.parent : null;
        if (parent != null) {
            AskEdit ask = new AskEdit(edit, parent);
            Long number = ask.proposalStandingFor(id);
            if (number != null) {
                ask.detach(number, Proposal.Status.PENDING, id + " was deleted");
            }
            ask.settle();
        }
        write(edit);
        String nextStep;
        if (parent != null) {
            nextStep = parent + " is no longer ready: the proposal " + id + " stood for is pending again. Decide on "
                    + "it with spec decide " + parent + ".";
        }
        else if (requirement.featureFile != null) {
            nextStep = "Scenarios tagged @" + id + " still exist in " + requirement.featureFile
                    + "; remove or retag them.";
        }
        else {
            nextStep = "Run spec validate to confirm the catalog still holds together.";
        }
        Map<String, Object> report = new LinkedHashMap<>();
        report.put("id", id);
        report.put("removed", removed);
        if (parent != null) {
            report.put("parent", parent);
        }
        report.put("written", true);
        report.put("nextStep", Replies.worded(nextStep));
        return report;
    }

    // ---------------------------------------------------------------- requirement_decide

    /**
     * Decisions recorded on an ask with no wizard: proposals accepted, rejected or excluded by number,
     * questions answered, the decomposition marked complete, the user's confirmation recorded. The automatic
     * kind may only accept what the review passes and may not confirm coverage.
     */
    Map<String, Object> decide(Arguments arguments) {
        String askId = arguments.required("id");
        Acceptance.By decidedBy = arguments.by();
        List<Long> accept = arguments.numbers("accept");
        List<Arguments> reject = arguments.objects("reject");
        List<Arguments> exclude = arguments.objects("exclude");
        List<Arguments> answers = arguments.objects("answers");
        Boolean complete = arguments.optionalFlag("complete");
        Boolean confirmed = arguments.optionalFlag("confirmed");
        CatalogEdit edit = new CatalogEdit(this.files.load());
        Requirement target = edit.require(askId);
        if (!target.isAsk()) {
            throw new SpecException(askId + " is an actionable requirement, not an ask; decisions are recorded on the "
                    + "ask it derives from" + (target.parent == null ? "" : " (" + target.parent + ")") + ".");
        }
        Acceptance.By by = Objects.requireNonNullElse(decidedBy, Acceptance.By.AUTOMATIC);
        if (by == Acceptance.By.AUTOMATIC && Boolean.TRUE.equals(confirmed)) {
            throw new SpecException("Confirming that the accepted requirements cover " + askId + " is the user's "
                    + "decision; pass it with --by user once they have said so.");
        }
        AskEdit work = new AskEdit(edit, askId);
        for (Arguments answer : answers) {
            work.answer(answer.number("number"), answer.required("answer"));
        }
        for (Arguments rejection : reject) {
            work.withdraw(rejection.number("number"), Proposal.Status.REJECTED, rejection.text("reason"));
        }
        for (Arguments exclusion : exclude) {
            work.withdraw(exclusion.number("number"), Proposal.Status.EXCLUDED, exclusion.text("reason"));
        }
        List<Long> acceptable = reviewPending(work);
        for (long number : accept) {
            Proposal proposal = work.proposal(number);
            if (proposal.status == Proposal.Status.ACCEPTED) {
                Requirement standing = edit.get(proposal.requirement);
                Acceptance.By standingBy = standing == null || standing.acceptance == null ? null
                        : standing.acceptance.by();
                if (standingBy == by || by == Acceptance.By.AUTOMATIC) {
                    continue;
                }
            }
            else if (by == Acceptance.By.AUTOMATIC && !acceptable.contains(number)) {
                throw new SpecException("Proposal " + number + " of " + askId + " does not pass the review ("
                        + String.join("; ", proposal.findings) + "), so it cannot be accepted automatically. Revise "
                        + "it, or pass --by user with the user's approval.");
            }
            work.accept(number, by);
        }
        if (complete != null) {
            Asks.setState(work.ask, complete ? Decomposition.State.COMPLETE : Decomposition.State.OPEN, null);
        }
        if (confirmed != null && work.ask.decomposition != null) {
            Asks.setState(work.ask, confirmed ? Decomposition.State.COMPLETE : work.ask.decomposition.state,
                    confirmed);
        }
        Asks.Readiness readiness = work.settle();
        boolean written = !accept.isEmpty() || !reject.isEmpty() || !exclude.isEmpty() || !answers.isEmpty()
                || complete != null || confirmed != null;
        if (written) {
            write(edit);
        }
        return decomposeReport(work.ask, readiness, written, CatalogFiles.projectPath(work.file));
    }

    /**
     * Review every pending proposal of the ask by the rules, recording the findings on it. Returns the
     * numbers of the proposals the rules would accept without a vote.
     */
    private List<Long> reviewPending(AskEdit work) {
        String request = Objects.requireNonNullElse(work.ask.request, "");
        List<Proposal> siblings = work.ask.proposals.stream().map(Proposal::copy).toList();
        String provisional = Ids.nextId(work.edit.catalog(), work.file);
        Spec merged = work.edit.merged();
        List<Long> acceptable = new ArrayList<>();
        for (Proposal proposal : work.ask.proposals) {
            if (proposal.status != Proposal.Status.PENDING) {
                continue;
            }
            String ownId = Objects.requireNonNullElse(proposal.requirement, provisional);
            Requirement candidate = Asks.requirementFrom(proposal, ownId, work.ask.id);
            List<String> structural = structuralFindings(merged, candidate);
            Asks.ProposalReview review = Asks.reviewProposal(proposal, request, merged, ownId, siblings);
            if (Asks.autoAcceptable(structural, review)) {
                acceptable.add(proposal.number);
            }
            List<String> recorded = new ArrayList<>(structural);
            recorded.addAll(review.blocking());
            recorded.addAll(Refiner.review(candidate));
            recorded.addAll(review.advisory());
            proposal.findings = recorded;
        }
        return acceptable;
    }

    private static Map<String, Object> decomposeReport(Requirement ask, Asks.Readiness readiness, boolean written,
            String file) {
        Decomposition.Mode mode = ask.decomposition == null ? Decomposition.Mode.AUTOMATIC : ask.decomposition.mode;
        String nextStep;
        if (readiness.ready()) {
            nextStep = ask.id + " is ready for implementation: run spec deliver " + ask.id + " to work its derived "
                    + "requirements, or spec show " + ask.id + " to read them.";
        }
        else {
            String fix = mode == Decomposition.Mode.AUTOMATIC
                    ? "Settle what is open with spec decide " + ask.id + " (accept, reject, exclude, or answer by "
                            + "number), or review it yourself with spec draft " + ask.id + " --interactive."
                    : "Run spec draft " + ask.id + " --interactive to finish the review, or spec decide " + ask.id
                            + " to record decisions directly.";
            nextStep = ask.id + " is not ready: " + String.join("; ", readiness.reasons()) + ". " + fix;
        }
        List<Question> open = new ArrayList<>(ask.questions.stream().filter(q -> q.answer == null).toList());
        open.sort(Comparator.comparing(q -> !q.blocking));
        Map<String, Object> report = new LinkedHashMap<>();
        report.put("ask", ask.id);
        report.put("mode", mode.wire());
        report.put("request", Objects.requireNonNullElse(ask.request, ""));
        report.put("derived", ask.derived);
        report.put("accepted", ask.proposals.stream().filter(p -> p.status == Proposal.Status.ACCEPTED)
            .map(p -> p.requirement).filter(Objects::nonNull).toList());
        report.put("pending", numbers(ask, Proposal.Status.PENDING));
        report.put("rejected", numbers(ask, Proposal.Status.REJECTED));
        report.put("excluded", numbers(ask, Proposal.Status.EXCLUDED));
        report.put("openQuestions", open.stream().map(SpecJson::tree).toList());
        report.put("ready", readiness.ready());
        if (!readiness.reasons().isEmpty()) {
            report.put("reasons", readiness.reasons());
        }
        report.put("written", written);
        report.put("file", file);
        report.put("nextStep", Replies.worded(nextStep));
        return report;
    }

    private static List<Long> numbers(Requirement ask, Proposal.Status status) {
        return ask.proposals.stream().filter(p -> p.status == status).map(p -> p.number).toList();
    }

    // ---------------------------------------------------------------- requirement_mark_implemented

    /**
     * Mark a requirement implemented, which only a GREEN test run allows. The phase is the one the newest
     * recorded run left, by {@code run_tests} or by the spec tool's own runs, and with no record it is START
     * and the call is refused. An actionable requirement needs a scenario tagged with its id and names that feature file
     * from then on; an ask needs to be ready, with every requirement it derives implemented already.
     */
    Map<String, Object> markImplemented(Arguments arguments) {
        String id = arguments.required("id");
        String phase = TddPhase.of(this.root);
        if (!phase.equals("GREEN")) {
            throw new SpecException("Requirements are only marked implemented on GREEN (current phase: " + phase
                    + "). Run the tests and make them pass first.");
        }
        CatalogEdit edit = new CatalogEdit(this.files.load());
        Requirement requirement = Optional.ofNullable(edit.get(id)).map(Requirement::copy).orElseThrow(
                () -> new SpecException("No requirement with id '" + id + "'. Call list_requirements to see valid ids."));
        String nextStep;
        if (requirement.isAsk()) {
            Asks.Readiness readiness = Asks.readiness(requirement, edit.merged());
            if (!readiness.ready()) {
                throw new SpecException(id + " is not ready for implementation (" + String.join("; ", readiness.reasons())
                        + "), so it cannot be implemented.");
            }
            Optional<Requirement> pending = requirement.derived.stream().map(edit::get).filter(Objects::nonNull)
                .filter(Requirement::isPending).findFirst();
            if (pending.isPresent()) {
                throw new SpecException(id + " is implemented when every derived requirement is, and "
                        + pending.get().id + " is still pending. Deliver it first (spec deliver " + pending.get().id
                        + ").");
            }
            nextStep = "Run validate - it checks every requirement derived from " + id + " is implemented.";
        }
        else {
            String tag = "@" + id;
            requirement.featureFile = this.features.list().stream().map(FeatureSummary::path)
                .filter(path -> this.features.read(path).allTags().contains(tag)).findFirst()
                .orElseThrow(() -> new SpecException("No scenario is tagged " + tag + " - implemented requirements "
                        + "need an executable scenario. Add one with spec scenario add, then mark " + id
                        + " implemented."));
            nextStep = "Run validate - it checks the " + tag + " scenario exists.";
        }
        requirement.status = "implemented";
        edit.put(requirement);
        write(edit);
        Map<String, Object> report = new LinkedHashMap<>();
        report.put("id", id);
        report.put("status", requirement.status);
        report.put("written", true);
        report.put("nextStep", nextStep);
        return report;
    }

    // ---------------------------------------------------------------- include_add

    /** List a spec file under a catalog document's includes, writing it as an empty spec when it is new. */
    Map<String, Object> include(Arguments arguments) {
        String path = arguments.required("path");
        String from = arguments.text("from");
        SpecCatalog catalog = this.files.load().copy();
        String child = SpecCatalog.resolveInclude("", CatalogFiles.catalogRelative(path)).orElseThrow(
                () -> new SpecException(path + " escapes the spec directory - keep every spec file under it."));
        if (!child.endsWith(".json")) {
            throw new SpecException(path + " is not a .json file - includes name requirement spec files.");
        }
        String parent = from == null ? catalog.root().path() : CatalogFiles.catalogRelative(from);
        if (catalog.file(parent).isEmpty()) {
            throw new SpecException(from + " is not part of the spec catalog. Run spec list to see where "
                    + "requirements live, or include it first.");
        }
        Map<String, Object> report = new LinkedHashMap<>();
        report.put("file", CatalogFiles.projectPath(child));
        report.put("parent", CatalogFiles.projectPath(parent));
        if (catalog.file(child).isPresent()) {
            report.put("created", false);
            report.put("written", false);
            report.put("nextStep", CatalogFiles.projectPath(child) + " is already part of the spec catalog.");
            return report;
        }
        boolean created = !this.files.readable(child);
        if (created) {
            this.files.write(CatalogFiles.projectPath(child), EMPTY_SPEC);
        }
        catalog.file(parent).orElseThrow().spec().includes.add(relativeTo(SpecCatalog.parentDir(parent), child));
        this.files.write(CatalogFiles.projectPath(parent), SpecJson.render(catalog.file(parent).orElseThrow().spec()));
        report.put("created", created);
        report.put("written", true);
        report.put("nextStep", "Draft into it with requirement_create and file.");
        return report;
    }

    /** {@code target}, relative to the root document's directory, written relative to {@code dir}. */
    static String relativeTo(String dir, String target) {
        if (dir.isEmpty()) {
            return target;
        }
        String[] dirParts = dir.split("/", -1);
        String[] targetParts = target.split("/", -1);
        int common = 0;
        while (common < dirParts.length && common < targetParts.length
                && dirParts[common].equals(targetParts[common])) {
            common++;
        }
        List<String> parts = new ArrayList<>();
        for (int i = common; i < dirParts.length; i++) {
            parts.add("..");
        }
        parts.addAll(List.of(targetParts).subList(common, targetParts.length));
        return String.join("/", parts);
    }

    private void write(CatalogEdit edit) {
        for (String file : edit.touched()) {
            this.files.write(CatalogFiles.projectPath(file),
                    SpecJson.render(edit.catalog().file(file).orElseThrow().spec()));
        }
    }
}
