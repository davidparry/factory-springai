package com.davidparry.factory.specmcp.rules;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.specmcp.catalog.Decomposition;
import com.davidparry.factory.specmcp.catalog.Proposal;
import com.davidparry.factory.specmcp.catalog.Requirement;
import com.davidparry.factory.specmcp.catalog.Spec;
import com.davidparry.factory.specmcp.catalog.SpecCatalog;
import com.davidparry.factory.specmcp.catalog.SpecFile;

import static com.davidparry.factory.specmcp.rules.Requirements.actionable;
import static com.davidparry.factory.specmcp.rules.Requirements.ask;
import static com.davidparry.factory.specmcp.rules.Requirements.child;
import static com.davidparry.factory.specmcp.rules.Requirements.proposal;
import static com.davidparry.factory.specmcp.rules.Requirements.question;
import static com.davidparry.factory.specmcp.rules.Requirements.spec;
import static org.assertj.core.api.Assertions.assertThat;

class ValidatorTest {

    private static final Validator VALIDATOR = new Validator(new Validator.FeatureFiles() {

        @Override
        public boolean exists(String path) {
            return Set.of("features/pay.feature").contains(path);
        }

        @Override
        public boolean hasTag(String path, String tag) {
            return Map.of("features/pay.feature", Set.of("@REQ-006")).get(path).contains(tag);
        }
    });

    private static List<String> issuesOf(List<String> issues, String id) {
        return issues.stream().filter(issue -> issue.startsWith(id + ":")).toList();
    }

    private static <T> T with(T value, Consumer<T> change) {
        change.accept(value);
        return value;
    }

    @Test
    void aDocumentNeedsAProjectAndRequirements() {
        Spec spec = spec();
        spec.project = " ";
        assertThat(VALIDATOR.validate(spec)).containsExactly("spec: the project name is missing",
                "spec: the requirements array is missing or empty");
    }

    @Test
    void everyRequirementIsCheckedForTheFieldsItNeeds() {
        Spec spec = spec(actionable("REQ-001"),
                with(actionable("req-2"), r -> {
                    r.title = "";
                    r.story = " ";
                    r.acceptanceCriteria = new ArrayList<>();
                    r.status = "done";
                    r.type = "weird";
                }),
                actionable("REQ-001"),
                with(actionable("REQ-003"), r -> r.acceptanceCriteria = new ArrayList<>(
                        List.of("when I pay then done", "Given x then y", "Given x when y"))),
                with(actionable("REQ-004"), r -> {
                    r.status = "implemented";
                    r.featureFile = "features/missing.feature";
                }),
                with(actionable("REQ-005"), r -> {
                    r.status = "Implemented";
                    r.featureFile = "features/pay.feature";
                }),
                with(actionable("REQ-006"), r -> {
                    r.status = "implemented";
                    r.featureFile = "features/pay.feature";
                }),
                with(actionable("REQ-007"), r -> r.featureFile = "features/missing.feature"),
                with(actionable("REQ-008"), r -> r.featureFile = " "),
                with(actionable("REQ-009"), r -> r.derived = new ArrayList<>(List.of("REQ-001"))),
                with(actionable("REQ-010"), r -> r.proposals = new ArrayList<>(List.of(proposal(1, "x", Proposal.Status.PENDING)))),
                with(actionable("REQ-011"), r -> r.questions = new ArrayList<>(List.of(question(1, false, null)))),
                with(actionable("REQ-012"), r -> r.featureFile = "features/pay.feature"));
        List<String> issues = VALIDATOR.validate(spec);
        assertThat(issuesOf(issues, "REQ-001")).containsExactly("REQ-001: duplicate id - every requirement needs its own");
        assertThat(issuesOf(issues, "req-2")).containsExactly(
                "req-2: id must look like REQ-007 (uppercase prefix, dash, number)",
                "req-2: title is missing",
                "req-2: user story is missing",
                "req-2: at least one acceptance criterion is required",
                "req-2: status must be 'pending' or 'implemented'",
                "req-2: type must be 'ask_requirement' or 'actionable_requirement'",
                "req-2: implemented requirements must name their featureFile - rerun spec mark-implemented req-2 on GREEN to backfill it");
        assertThat(issuesOf(issues, "REQ-003")).containsExactly(
                "REQ-003: criterion \"when I pay then done\" must be phrased Given/When/Then",
                "REQ-003: criterion \"Given x then y\" must be phrased Given/When/Then",
                "REQ-003: criterion \"Given x when y\" must be phrased Given/When/Then");
        assertThat(issuesOf(issues, "REQ-004")).containsExactly("REQ-004: featureFile features/missing.feature does not exist");
        assertThat(issuesOf(issues, "REQ-005")).containsExactly("REQ-005: no scenario tagged @REQ-005 in features/pay.feature"
                + " - implemented requirements need executable scenarios");
        assertThat(issuesOf(issues, "REQ-006")).isEmpty();
        assertThat(issuesOf(issues, "REQ-007")).isEmpty();
        assertThat(issuesOf(issues, "REQ-008")).isEmpty();
        assertThat(issuesOf(issues, "REQ-012")).isEmpty();
        for (String id : List.of("REQ-009", "REQ-010", "REQ-011")) {
            assertThat(issuesOf(issues, id)).containsExactly(id + ": derived, proposals, and questions belong on an ask_requirement");
        }
    }

    @Test
    void anAskKeepsItsRequestAndItsDecomposition() {
        Requirement noRequest = with(ask("ASK-001", Decomposition.Mode.AUTOMATIC), a -> {
            a.request = null;
            a.decomposition = null;
        });
        Requirement blankRequest = with(ask("ASK-002", Decomposition.Mode.AUTOMATIC), a -> a.request = " ");
        List<String> issues = VALIDATOR.validate(spec(noRequest, blankRequest, ask("ASK-003", Decomposition.Mode.AUTOMATIC)));
        assertThat(issuesOf(issues, "ASK-001")).containsExactly("ASK-001: an ask must keep its original request text",
                "ASK-001: an ask must record its decomposition");
        assertThat(issuesOf(issues, "ASK-002")).containsExactly("ASK-002: an ask must keep its original request text");
        assertThat(issuesOf(issues, "ASK-003")).isEmpty();
    }

    @Test
    void parentsAndDerivedRequirementsNameEachOther() {
        Requirement listing = with(ask("ASK-003", Decomposition.Mode.AUTOMATIC), a -> {
            a.status = "implemented";
            a.derived = new ArrayList<>(List.of("REQ-404", "REQ-006", "REQ-001", "ASK-004", "REQ-015"));
            a.proposals = new ArrayList<>(List.of(with(proposal(1, "a", Proposal.Status.ACCEPTED), p -> p.requirement = "REQ-405"),
                    proposal(2, "b", Proposal.Status.PENDING),
                    with(proposal(3, "c", Proposal.Status.ACCEPTED), p -> p.requirement = "REQ-015")));
            a.decomposition.ready = true;
        });
        Requirement nested = with(ask("ASK-004", Decomposition.Mode.AUTOMATIC), a -> a.parent = "ASK-003");
        Requirement finished = with(ask("ASK-005", Decomposition.Mode.AUTOMATIC), a -> a.status = "implemented");
        Spec spec = spec(actionable("REQ-001"),
                with(actionable("REQ-006"), r -> {
                    r.status = "implemented";
                    r.featureFile = "features/pay.feature";
                }),
                with(actionable("REQ-012"), r -> r.parent = "ASK-404"),
                with(actionable("REQ-013"), r -> r.parent = "REQ-001"),
                child("REQ-014", "ASK-003"),
                child("REQ-015", "ASK-003"),
                listing, nested, finished);
        List<String> issues = VALIDATOR.validate(spec);
        assertThat(issuesOf(issues, "REQ-012")).containsExactly("REQ-012: parent ASK-404 is not in the spec");
        assertThat(issuesOf(issues, "REQ-013")).containsExactly("REQ-013: parent REQ-001 is not an ask_requirement");
        assertThat(issuesOf(issues, "REQ-014")).containsExactly(
                "REQ-014: names ASK-003 as its parent but ASK-003 does not list it under derived");
        assertThat(issuesOf(issues, "REQ-015")).isEmpty();
        assertThat(issuesOf(issues, "ASK-003")).containsExactly(
                "ASK-003: derived requirement REQ-404 is not in the spec",
                "ASK-003: lists REQ-006 under derived but REQ-006 does not name ASK-003 as its parent",
                "ASK-003: lists REQ-001 under derived but REQ-001 does not name ASK-003 as its parent",
                "ASK-003: derived requirement ASK-004 is an ask, and asks derive actionable requirements only",
                "ASK-003: proposal 1 names REQ-405, which is not in the spec",
                "ASK-003: ready is recorded as true but its children say false - run spec decide ASK-003 to settle it",
                "ASK-003: an implemented ask needs every derived requirement implemented, and REQ-001 is pending");
        assertThat(issuesOf(issues, "ASK-004")).isEmpty();
        assertThat(issuesOf(issues, "ASK-005")).isEmpty();
    }

    @Test
    void aCatalogIsCheckedAcrossItsFiles() {
        Spec root = spec(actionable("REQ-001"));
        root.includes = List.of("payments.json");
        Spec payments = spec(actionable("REQ-001"), actionable("REQ-002"), actionable("REQ-002"));
        List<String> issues = VALIDATOR.validateCatalog(new SpecCatalog(List.of(new SpecFile("requirements.json", root),
                new SpecFile("payments.json", payments))));
        assertThat(issues).containsExactly("REQ-001: duplicate id - also declared in requirements.json",
                "REQ-002: duplicate id - every requirement needs its own");
        Spec unnamed = spec();
        unnamed.project = "";
        assertThat(VALIDATOR.validateCatalog(new SpecCatalog(List.of(new SpecFile("requirements.json", unnamed)))))
            .containsExactly("spec: the project name is missing", "spec: the requirements array is missing or empty");
    }

    @Test
    void duplicatesAndRepeatedIncludesAreRepairedInTheFileNotByRewording() {
        String duplicate = "REQ-001: duplicate id - every requirement needs its own";
        String twice = "spec: a.json is included more than once - include every spec file exactly once";
        assertThat(Validator.isStructuralIssue(duplicate)).isTrue();
        assertThat(Validator.isStructuralIssue(twice)).isTrue();
        assertThat(Validator.isStructuralIssue("REQ-001: title is missing")).isFalse();
        assertThat(Validator.structuralRepair(List.of("REQ-001: title is missing"))).isEmpty();
        assertThat(Validator.structuralRepair(List.of(duplicate))).hasValueSatisfying(repair -> assertThat(repair)
            .startsWith("A duplicate id is catalog structure").doesNotContain("included more than once")
            .endsWith("Validate again once the file is fixed."));
        assertThat(Validator.structuralRepair(List.of(twice))).hasValueSatisfying(repair -> assertThat(repair)
            .startsWith("A spec file included more than once is catalog structure"));
    }
}
