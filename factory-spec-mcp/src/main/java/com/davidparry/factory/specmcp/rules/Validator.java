package com.davidparry.factory.specmcp.rules;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.davidparry.factory.specmcp.catalog.Proposal;
import com.davidparry.factory.specmcp.catalog.Requirement;
import com.davidparry.factory.specmcp.catalog.Spec;
import com.davidparry.factory.specmcp.catalog.SpecCatalog;
import com.davidparry.factory.specmcp.catalog.SpecFile;
import com.davidparry.factory.specmcp.catalog.Words;

/**
 * Structural validation of a spec: whether it is usable at all, as opposed to how well it is worded. Every
 * issue starts with the id it is about, or {@code spec:} for the document. Questions about feature files go
 * through {@link FeatureFiles}, so the rules read no files themselves.
 */
public final class Validator {

    private static final String DUPLICATE_ID = "duplicate id";

    private static final String INCLUDED_TWICE = "is included more than once";

    private final FeatureFiles featureFiles;

    public Validator(FeatureFiles featureFiles) {
        this.featureFiles = featureFiles;
    }

    /** What validation needs to know about the project's feature files. */
    public interface FeatureFiles {

        /** Whether {@code path}, relative to the project root, is a file. */
        boolean exists(String path);

        /** Whether the feature file at {@code path} carries {@code tag}, {@code @} included. */
        boolean hasTag(String path, String tag);
    }

    /** Whether an issue is about the shape of the catalog rather than the words in it. */
    public static boolean isStructuralIssue(String issue) {
        return issue.contains(DUPLICATE_ID) || issue.contains(INCLUDED_TWICE);
    }

    /**
     * What to do about the catalog-structure issues among {@code issues}, or empty when they are all about
     * wording. No tool deletes a duplicate or removes an include, so for these two the file edit is the remedy.
     */
    public static Optional<String> structuralRepair(List<String> issues) {
        List<String> advice = new ArrayList<>();
        if (issues.stream().anyMatch(issue -> issue.contains(DUPLICATE_ID))) {
            advice.add("A duplicate id is catalog structure, not wording: no tool can delete a requirement, so open "
                    + "the spec file the issue names and remove the duplicate requirement object, or give it an id "
                    + "nothing else uses.");
        }
        if (issues.stream().anyMatch(issue -> issue.contains(INCLUDED_TWICE))) {
            advice.add("A spec file included more than once is catalog structure, not wording: no tool can remove "
                    + "an include, so open the parent spec file the issue names and delete the repeated entry from "
                    + "its \"includes\" array.");
        }
        if (advice.isEmpty()) {
            return Optional.empty();
        }
        advice.add("Editing the spec file directly is the remedy for these - the rule against hand-editing covers "
                + "wording, not catalog structure. Validate again once the file is fixed.");
        return Optional.of(String.join(" ", advice));
    }

    /** Every issue in one document, empty when it is valid. */
    public List<String> validate(Spec spec) {
        List<String> issues = new ArrayList<>();
        if (Words.isBlank(spec.project)) {
            issues.add("spec: the project name is missing");
        }
        if (spec.requirements.isEmpty()) {
            issues.add("spec: the requirements array is missing or empty");
            return issues;
        }
        Map<String, String> seen = new HashMap<>();
        spec.requirements.forEach(requirement -> validateRequirement(requirement, null, seen, issues));
        validateLinks(spec.requirements, issues);
        return issues;
    }

    /**
     * Every issue in the whole tree. The project name is only required on the root, and a duplicate id across
     * two files names the file that declared it first.
     */
    public List<String> validateCatalog(SpecCatalog catalog) {
        List<String> issues = new ArrayList<>();
        if (Words.isBlank(catalog.root().spec().project)) {
            issues.add("spec: the project name is missing");
        }
        if (catalog.files().stream().allMatch(file -> file.spec().requirements.isEmpty())) {
            issues.add("spec: the requirements array is missing or empty");
            return issues;
        }
        Map<String, String> seen = new HashMap<>();
        for (SpecFile file : catalog.files()) {
            file.spec().requirements.forEach(requirement -> validateRequirement(requirement, file.path(), seen, issues));
        }
        validateLinks(catalog.merged().requirements, issues);
        return issues;
    }

    private void validateRequirement(Requirement r, String file, Map<String, String> seen, List<String> issues) {
        String id = r.id;
        if (!Ids.isIdShape(id)) {
            issues.add(id + ": id must look like REQ-007 (uppercase prefix, dash, number)");
        }
        if (seen.containsKey(id)) {
            String first = seen.get(id);
            issues.add(first != null && !first.equals(file)
                    ? id + ": duplicate id - also declared in " + first
                    : id + ": duplicate id - every requirement needs its own");
        }
        else {
            seen.put(id, file);
        }
        if (Words.isBlank(r.title)) {
            issues.add(id + ": title is missing");
        }
        if (Words.isBlank(r.story)) {
            issues.add(id + ": user story is missing");
        }
        if (r.acceptanceCriteria.isEmpty()) {
            issues.add(id + ": at least one acceptance criterion is required");
        }
        for (String criterion : r.acceptanceCriteria) {
            String lower = Words.lower(criterion);
            if (!lower.contains("given") || !lower.contains("when") || !lower.contains("then")) {
                issues.add(id + ": criterion \"" + criterion + "\" must be phrased Given/When/Then");
            }
        }
        String status = Words.lower(r.status);
        if (!status.equals("pending") && !status.equals("implemented")) {
            issues.add(id + ": status must be 'pending' or 'implemented'");
        }
        if (r.type != null && !r.type.equals(Requirement.ASK) && !r.type.equals(Requirement.ACTIONABLE)) {
            issues.add(id + ": type must be '" + Requirement.ASK + "' or '" + Requirement.ACTIONABLE + "'");
        }
        if (r.isAsk()) {
            if (r.request == null || Words.isBlank(r.request)) {
                issues.add(id + ": an ask must keep its original request text");
            }
            if (r.decomposition == null) {
                issues.add(id + ": an ask must record its decomposition");
            }
            return;
        }
        if (!r.derived.isEmpty() || !r.proposals.isEmpty() || !r.questions.isEmpty()) {
            issues.add(id + ": derived, proposals, and questions belong on an " + Requirement.ASK);
        }
        validateFeatureFile(r, id, issues);
    }

    private void validateFeatureFile(Requirement r, String id, List<String> issues) {
        String feature = r.featureFile == null || Words.isBlank(r.featureFile) ? null : r.featureFile;
        if (feature == null) {
            if (!r.isPending()) {
                issues.add(id + ": implemented requirements must name their featureFile - rerun spec "
                        + "mark-implemented " + id + " on GREEN to backfill it");
            }
            return;
        }
        if (!this.featureFiles.exists(feature)) {
            if (!r.isPending()) {
                issues.add(id + ": featureFile " + feature + " does not exist");
            }
            return;
        }
        if (!r.isPending() && !this.featureFiles.hasTag(feature, "@" + id)) {
            issues.add(id + ": no scenario tagged @" + id + " in " + feature
                    + " - implemented requirements need executable scenarios");
        }
    }

    private static void validateLinks(List<Requirement> requirements, List<String> issues) {
        Spec spec = new Spec();
        spec.requirements = requirements;
        for (Requirement r : requirements) {
            String id = r.id;
            if (r.parent != null) {
                Requirement parent = find(requirements, r.parent);
                if (parent == null) {
                    issues.add(id + ": parent " + r.parent + " is not in the spec");
                }
                else if (!parent.isAsk()) {
                    issues.add(id + ": parent " + r.parent + " is not an " + Requirement.ASK);
                }
                else if (!parent.derived.contains(id)) {
                    issues.add(id + ": names " + r.parent + " as its parent but " + r.parent
                            + " does not list it under derived");
                }
            }
            if (!r.isAsk()) {
                continue;
            }
            for (String child : r.derived) {
                Requirement derived = find(requirements, child);
                if (derived == null) {
                    issues.add(id + ": derived requirement " + child + " is not in the spec");
                }
                else if (!id.equals(derived.parent)) {
                    issues.add(id + ": lists " + child + " under derived but " + child + " does not name " + id
                            + " as its parent");
                }
                else if (derived.isAsk()) {
                    issues.add(id + ": derived requirement " + child
                            + " is an ask, and asks derive actionable requirements only");
                }
            }
            for (Proposal proposal : r.proposals) {
                if (proposal.requirement != null && find(requirements, proposal.requirement) == null) {
                    issues.add(id + ": proposal " + proposal.number + " names " + proposal.requirement
                            + ", which is not in the spec");
                }
            }
            if (r.decomposition != null) {
                boolean actual = Asks.readiness(r, spec).ready();
                if (r.decomposition.ready != actual) {
                    issues.add(id + ": ready is recorded as " + r.decomposition.ready + " but its children say " + actual
                            + " - run spec decide " + id + " to settle it");
                }
            }
            if (!r.isPending()) {
                r.derived.stream().map(child -> find(requirements, child)).filter(c -> c != null && c.isPending())
                    .findFirst()
                    .ifPresent(pending -> issues.add(id + ": an implemented ask needs every derived requirement "
                            + "implemented, and " + pending.id + " is pending"));
            }
        }
    }

    private static Requirement find(List<Requirement> requirements, String id) {
        return requirements.stream().filter(r -> r.id.equals(id)).findFirst().orElse(null);
    }
}
