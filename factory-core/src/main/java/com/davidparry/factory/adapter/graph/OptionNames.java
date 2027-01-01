package com.davidparry.factory.adapter.graph;

import java.util.ArrayList;
import java.util.List;

import com.davidparry.factory.domain.assurance.OptionScore;
import com.davidparry.factory.domain.assurance.OptionScores;
import com.davidparry.factory.domain.assurance.SecurityFinding;
import com.davidparry.factory.domain.assurance.SecurityReview;
import com.davidparry.factory.domain.design.ComponentDraft;

/**
 * Reads a reviewer's option name as the option id. A score or finding that names a component id
 * or name belonging to exactly one option is read as that option.
 */
final class OptionNames {

    private OptionNames() {
    }

    static OptionScores aligned(ComponentDraft draft, OptionScores scores) {
        return new OptionScores(scores.scores().stream()
                .map(score -> new OptionScore(resolve(draft, score.option()), score.score(), score.reason()))
                .toList());
    }

    static SecurityReview aligned(ComponentDraft draft, SecurityReview review) {
        List<SecurityFinding> findings = review.findings().stream()
                .map(finding -> finding.subject().isEmpty() ? finding
                        : new SecurityFinding(finding.area(), finding.severity(), finding.title(), finding.evidence(),
                                finding.remediation(), resolve(draft, finding.subject())))
                .toList();
        List<OptionScore> options = review.options().stream()
                .map(score -> new OptionScore(resolve(draft, score.option()), score.score(), score.reason()))
                .toList();
        return new SecurityReview(review.summary(), review.confidence(), findings, review.requirements(), options,
                review.proposals());
    }

    static String resolve(ComponentDraft draft, String named) {
        if (draft.options().stream().anyMatch(option -> option.id().equals(named))) {
            return named;
        }
        List<String> hits = new ArrayList<>();
        for (ComponentDraft.Alternative option : draft.options()) {
            if (option.components().stream()
                    .anyMatch(component -> named.equals(component.id()) || named.equals(component.name()))) {
                hits.add(option.id());
            }
        }
        return hits.size() == 1 ? hits.getFirst() : named;
    }
}
