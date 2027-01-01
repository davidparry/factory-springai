package com.davidparry.factory.domain.delivery;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.jspecify.annotations.Nullable;

import com.davidparry.factory.domain.design.TechnicalDesign;
import com.davidparry.factory.domain.testing.ProjectFacts;
import com.davidparry.factory.domain.testing.RedTests;
import com.davidparry.factory.domain.testing.ScenarioDraft;
import com.davidparry.factory.domain.testing.SpecRequirement;

/** Approved inputs, the current evidence if already applied, and the findings the next attempt must address. */
public record DeliveryBrief(String story, TechnicalDesign design, ScenarioDraft scenarios, RedTests tests,
        List<SpecRequirement> requirements, ProjectFacts project, List<String> notes,
        String redFingerprint, @Nullable DeliveryEvidence evidence, @Nullable DeliveryBuild build) {

    public String render() {
        StringBuilder text = new StringBuilder(story).append("\n\nTechnical design:\n").append(design.design())
                .append("\n\nConfirmed requirements:\n").append(requirements)
                .append("\n\nProject facts:\n").append(project.text())
                .append("\n\nReviewed scenarios:\n").append(scenarios)
                .append("\n\nReviewed tests and observed RED outcomes:\n").append(tests)
                .append("\n\nFeedback:\n").append(String.join("\n", notes));
        if (evidence != null) {
            appendChecklist(text, evidence);
            text.append("\n\nObserved change (before and after content):\n").append(evidence);
        }
        if (build != null) {
            text.append("\n\nIndependent build evidence:\n").append(build);
        }
        return text.toString();
    }

    private void appendChecklist(StringBuilder text, DeliveryEvidence candidate) {
        text.append("\n\nApproval checklist (identities only, not a verdict):")
                .append("\nRequired requirementIds by repository: ");
        Map<String, List<String>> ids = new LinkedHashMap<>();
        requirements.forEach(requirement -> ids.computeIfAbsent(requirement.repository(), ignored ->
                new ArrayList<>()).add(requirement.id()));
        text.append(ids);
        Map<Unit, List<String>> testsByUnit = new LinkedHashMap<>();
        for (DeliveryEvidence.Change change : candidate.changes()) {
            text.append("\n  Changed file: repository=").append(change.repository())
                    .append(", unit=").append(change.unit()).append(", path=").append(change.path())
                    .append(", requirementIds=").append(change.requirementIds());
            testsByUnit.computeIfAbsent(new Unit(change.repository(), change.unit()),
                    ignored -> DeliveryChecks.redTests(tests.runs(), change));
        }
        testsByUnit.forEach((unit, names) -> {
            text.append("\n  Eligible RED tests for ").append(unit.repository()).append(" / ").append(unit.id()).append(':');
            names.forEach(name -> text.append("\n    ").append(name));
        });
    }

    private record Unit(String repository, String id) {
    }

    public DeliveryBrief with(List<SpecRequirement> current, ProjectFacts facts, List<String> feedback) {
        return new DeliveryBrief(story, design, scenarios, tests, current, facts, feedback, redFingerprint, evidence,
                build);
    }
}
