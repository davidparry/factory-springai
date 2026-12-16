package com.davidparry.factory.specmcp.tools;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.davidparry.factory.specmcp.catalog.CatalogFiles;
import com.davidparry.factory.specmcp.catalog.Proposal;
import com.davidparry.factory.specmcp.catalog.Requirement;
import com.davidparry.factory.specmcp.catalog.Spec;
import com.davidparry.factory.specmcp.catalog.SpecCatalog;
import com.davidparry.factory.specmcp.catalog.SpecException;
import com.davidparry.factory.specmcp.features.FeatureSummary;
import com.davidparry.factory.specmcp.features.ProjectFeatures;
import com.davidparry.factory.specmcp.rules.Asks;
import com.davidparry.factory.specmcp.rules.Refiner;
import com.davidparry.factory.specmcp.rules.Validator;

/**
 * The tools that only read: the requirement list, one requirement with its locations and workflow hint,
 * the feature files, catalog validation, and the wording review. Nothing here writes a file.
 */
final class SpecReads {

    private static final String STEP_DEFINITIONS = "kata/src/test/java/com/davidparry/workshop/kata/"
            + "StringCalculatorSteps.java";

    private static final String TEST_LOCATION = "kata/src/test/java/com/davidparry/workshop/kata/"
            + "StringCalculatorTest.java";

    private static final String PRODUCTION_LOCATION = "kata/src/main/java/com/davidparry/workshop/kata/"
            + "StringCalculator.java";

    private final CatalogFiles files;

    private final ProjectFeatures features;

    SpecReads(CatalogFiles files, ProjectFeatures features) {
        this.files = files;
        this.features = features;
    }

    private static SpecException unknownId(String id) {
        return new SpecException("No requirement with id '" + id + "'. Call list_requirements to see valid ids.");
    }

    /** Every requirement in catalog order, each naming the file it lives in. */
    Map<String, Object> list(Arguments arguments) {
        SpecCatalog catalog = this.files.load();
        List<Map<String, Object>> requirements = new ArrayList<>();
        catalog.files().forEach(file -> file.spec().requirements.forEach(r -> {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", r.id);
            row.put("title", r.title);
            row.put("status", r.status);
            row.put("file", CatalogFiles.projectPath(file.path()));
            requirements.add(row);
        }));
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("project", catalog.merged().project);
        body.put("requirements", requirements);
        return body;
    }

    /** One requirement with where its scenario, steps, test and code go, and what to do next. */
    Map<String, Object> get(Arguments arguments) {
        String id = arguments.required("id");
        Spec spec = this.files.load().merged();
        Requirement r = spec.requirements.stream().filter(entry -> entry.id.equals(id)).findFirst()
            .orElseThrow(() -> unknownId(id));
        String hint;
        Asks.Readiness readiness = null;
        if (r.isAsk()) {
            readiness = Asks.readiness(r, spec);
            hint = readiness.ready()
                    ? "This ask is ready: deliver its derived requirements (" + String.join(", ", r.derived)
                            + ") one by one, each through its own scenario. spec deliver marks the ask implemented "
                            + "once the last of them lands; spec mark-implemented does the same by hand."
                    : "This ask is not ready for implementation. Settle what is open with requirement_decide " + r.id
                            + " (or spec decide " + r.id + "), or review it with spec draft " + r.id
                            + " --interactive - do not implement its derived requirements yet.";
        }
        else {
            hint = "Write the Gherkin scenario for this requirement in the feature file first (tag it @" + r.id
                    + "), reuse or add step definitions, then run_tests to see RED.";
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("id", r.id);
        body.put("title", r.title);
        body.put("status", r.status);
        body.put("story", r.story);
        body.put("acceptanceCriteria", r.acceptanceCriteria);
        putPresent(body, "featureLocation", r.featureFile);
        body.put("stepDefinitions", STEP_DEFINITIONS);
        body.put("testLocation", TEST_LOCATION);
        body.put("productionLocation", PRODUCTION_LOCATION);
        body.put("workflowHint", hint);
        putPresent(body, "type", r.type);
        putPresent(body, "request", r.request);
        putPresent(body, "parent", r.parent);
        putNonEmpty(body, "derived", r.derived);
        putPresent(body, "acceptedBy", r.acceptance == null ? null : r.acceptance.by().wire());
        if (readiness != null) {
            body.put("ready", readiness.ready());
            putNonEmpty(body, "reasons", readiness.reasons());
        }
        putNonEmpty(body, "pending", r.proposals.stream().filter(p -> p.status == Proposal.Status.PENDING)
            .map(p -> p.number).toList());
        putNonEmpty(body, "openQuestions", r.questions.stream().filter(q -> q.answer == null)
            .map(q -> q.number + ": " + q.text).toList());
        return body;
    }

    /** The catalog checked as it stands on disk: a load failure is the one issue. */
    Map<String, Object> validate(Arguments arguments) {
        List<String> issues;
        try {
            issues = new Validator(this.features.textual()).validateCatalog(this.files.load());
        }
        catch (SpecException ex) {
            issues = List.of(ex.getMessage());
        }
        boolean valid = issues.isEmpty();
        String repair = Validator.structuralRepair(issues).orElse(null);
        String nextStep;
        if (repair != null) {
            nextStep = issues.stream().allMatch(Validator::isStructuralIssue) ? repair
                    : repair + " Call requirement_reword for the remaining wording issues - never edit the requirements "
                            + "file by hand for those.";
        }
        else if (valid) {
            nextStep = "The spec is valid. Call get_requirement for a pending requirement and write its Gherkin "
                    + "scenario from the acceptance criteria.";
        }
        else {
            nextStep = "Call requirement_reword to fix the issues - never edit the requirements file by hand - then "
                    + "call validate_spec again. Iterate until valid is true before writing scenarios or code.";
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("valid", valid);
        body.put("issues", issues);
        body.put("nextStep", nextStep);
        return body;
    }

    /** The wording review of one requirement, by the deterministic rules alone. */
    Map<String, Object> refine(Arguments arguments) {
        String id = arguments.required("id");
        Requirement requirement = this.files.load().merged().requirements.stream()
            .filter(entry -> entry.id.equals(id)).findFirst().orElseThrow(() -> unknownId(id));
        List<String> findings = Refiner.review(requirement);
        boolean clean = findings.isEmpty();
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("id", id);
        body.put("clean", clean);
        body.put("findings", findings);
        body.put("nextStep", clean
                ? "The wording reads clean. Confirm it with the developer, then write the Gherkin scenario from the "
                        + "acceptance criteria."
                : "Call requirement_reword to address each finding - never edit the requirements file by hand - then "
                        + "run validate_spec and call refine_requirement again. Iterate until there are no findings.");
        return body;
    }

    /** Every feature file under the project root: path, feature name and scenario count. */
    List<Map<String, Object>> featureList(Arguments arguments) {
        return this.features.list().stream().map(FeatureSummary::tree).toList();
    }

    /** One parsed feature file: tags, scenarios and steps. */
    Map<String, Object> featureRead(Arguments arguments) {
        return this.features.read(arguments.required("path")).tree();
    }

    private static void putPresent(Map<String, Object> body, String key, Object value) {
        if (value != null) {
            body.put(key, value);
        }
    }

    private static void putNonEmpty(Map<String, Object> body, String key, List<?> value) {
        if (!value.isEmpty()) {
            body.put(key, value);
        }
    }
}
