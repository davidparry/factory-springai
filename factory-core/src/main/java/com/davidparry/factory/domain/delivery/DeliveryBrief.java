package com.davidparry.factory.domain.delivery;

import java.util.List;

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
            text.append("\n\nObserved change (before and after content):\n").append(evidence);
        }
        if (build != null) {
            text.append("\n\nIndependent build evidence:\n").append(build);
        }
        return text.toString();
    }

    public DeliveryBrief with(List<SpecRequirement> current, ProjectFacts facts, List<String> feedback) {
        return new DeliveryBrief(story, design, scenarios, tests, current, facts, feedback, redFingerprint, evidence,
                build);
    }
}
