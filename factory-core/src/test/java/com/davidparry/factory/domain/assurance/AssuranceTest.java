package com.davidparry.factory.domain.assurance;

import java.util.List;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AssuranceTest {

    private static Assessment scored(double confidence, int... scores) {
        return new Assessment(java.util.Arrays.stream(scores).mapToObj(s -> new Assessment.Score("c", s, "e"))
                .toList(), 0, confidence, List.of("thin"), List.of()).heldTo(70);
    }

    private static SecurityFinding finding(String severity, String subject) {
        return new SecurityFinding("auth", severity, "open", "file", "close it", subject);
    }

    @Test
    void acceptanceNeedsScoresAboveTheThresholdAndConfidence() {
        assertThat(scored(0.9, 80, 90).accepted()).isTrue();
        assertThat(scored(0.9).accepted()).isFalse();
        assertThat(scored(0.9, 60).accepted()).isFalse();
        assertThat(scored(0.2, 90).accepted()).isFalse();
        assertThat(scored(0.9, 100, 100, 40).accepted()).isFalse();
        assertThat(new Assessment(null, 70, 3, null, null).confidence()).isEqualTo(1.0);
    }

    @Test
    void advicePrefersRemediation() {
        assertThat(scored(0.9, 50).advice()).isEqualTo("scored 50 of the 70 needed: thin");
        Assessment told = new Assessment(List.of(), 70, 1, List.of("thin"), List.of("add tests"));
        assertThat(told.advice()).endsWith("add tests");
        Judged judged = Judged.of("s#1", "s", "j", 10, scored(0.9, 80));
        assertThat(judged.accepted()).isTrue();
        assertThat(judged.score()).isEqualTo(80);
    }

    @Test
    void aBriefShowsOnlyThePartsItHas() {
        Rubric rubric = new Rubric("quality.judge", 75, List.of("complete"));
        String bare = new JudgeBrief("a", rubric, "", "", "", null, null, "out").render();
        assertThat(bare).contains("## Criteria").doesNotContain("## Requirements");
        String full = new JudgeBrief("a", rubric, "x".repeat(JudgeBrief.PART + 1), "t", "u", List.of("tool"), "e",
                "o").render();
        assertThat(full).contains("[cut]", "tool", "previous attempt");
        assertThat(Rubric.NONE.criteria()).isEmpty();
    }

    @Test
    void aRatingLosesWeightAndIsCappedByACriticalFinding() {
        assertThat(Severity.of("HIGH")).isEqualTo(Severity.HIGH);
        assertThat(Severity.of("odd")).isEqualTo(Severity.MEDIUM);
        assertThat(SecurityRating.of(List.of(), 0.8)).isEqualTo(new SecurityRating(100, "A", 0.8, false));
        assertThat(SecurityRating.of(List.of(finding("high", "")), 1).grade()).isEqualTo("A");
        assertThat(SecurityRating.of(List.of(finding("high", ""), finding("high", "")), 1).grade()).isEqualTo("C");
        SecurityRating capped = SecurityRating.of(List.of(finding("critical", "")), 1);
        assertThat(capped.score()).isEqualTo(SecurityRating.CRITICAL_CAP);
        assertThat(capped.blocked()).isTrue();
    }

    @Test
    void aReportBlocksOnlyOnCriticalFindingsAboutTheWholeChange() {
        SecurityReview review = new SecurityReview("s", 0.7, List.of(finding("low", ""), finding("critical", "b")),
                List.of("r"), null);
        assertThat(SecurityReport.of(SecurityReport.DESIGN, review).blocked()).isFalse();
        SecurityReport report = SecurityReport.of(SecurityReport.DESIGN, review.with(List.of(finding("critical", ""))));
        assertThat(report.blocked()).isTrue();
        assertThat(report.blockers()).containsExactly("[critical] auth: open (file) Fix: close it");
        String brief = new SecurityBrief("design", "ev", List.of(finding("low", "")), List.of("req"), "work").render();
        assertThat(brief).contains("Checkpoint: design", "[low]", "req", "work", "Auto-approve", "on");
        assertThat(new SecurityBrief("design", "ev", List.of(), List.of(), "work", false).render()).contains("off");
        assertThat(new SecurityBrief("design", "ev", List.of(), List.of(), "work", null).render()).contains("on");
        SecurityProposal proposal = new SecurityProposal("open", "critical", "close it", "Close the opening.");
        assertThat(proposal.critical()).isTrue();
        assertThat(new SecurityProposal("n", "low", "f", "r").critical()).isFalse();
        SecurityReview rejected = new SecurityReview("s", 0.7, List.of(finding("critical", "")), List.of("r"),
                List.of(), List.of(proposal));
        assertThat(rejected.rejected()).isTrue();
        assertThat(rejected.criticalProposals()).containsExactly(proposal);
        assertThat(rejected.with(List.of()).proposals()).containsExactly(proposal);
        assertThat(new SecurityReviewPolicy(false).autoApprove()).isFalse();
    }

    @Test
    void selectionDropsBlockedAndUnscoredOptions() {
        OptionScores design = new OptionScores(List.of(new OptionScore("a", 60, ""), new OptionScore("b", 100, ""),
                new OptionScore("c", 80, ""), new OptionScore("d", 90, "")));
        SecurityReview security = new SecurityReview("", 1, List.of(finding("critical", "b"), finding("low", "c")),
                List.of(), List.of(new OptionScore("a", 60, ""), new OptionScore("b", 100, ""),
                        new OptionScore("c", 80, ""), new OptionScore("e", 90, "")));
        Selection selection = Selection.of(List.of("a", "b", "c", "d", "e"), design, security, true);
        assertThat(selection.chosen()).isEqualTo("c");
        assertThat(selection.none()).isFalse();
        assertThat(Selection.of(List.of("b"), design, security, false).none()).isTrue();
        assertThat(new Violation(Violation.TRANSITION, "high", "s", "d").kind()).isEqualTo("transition");
    }

    @Test
    void aComparedDraftNamesEveryOptionTheReviewersMustScore() {
        String compared = "story\n\nOption primary (id | name | responsibility | requirement ids):\n"
                + "- ADP-1 | Adoption | adopt | AC-1\n\nOption alt-split (id | name | responsibility | requirement ids):\n";
        assertThat(OptionBrief.idsIn(compared)).containsExactly("primary", "alt-split");
        assertThat(new OptionBrief(compared).optionIds()).containsExactly("primary", "alt-split");
        assertThat(OptionBrief.idsIn(null)).isEmpty();
        assertThat(OptionBrief.idsIn("no options")).isEmpty();
        assertThat(OptionBrief.idsIn("Option primary without an id marker")).isEmpty();
        OptionScores.requireEvery(compared, List.of(new OptionScore("primary", 80, ""),
                new OptionScore("alt-split", 70, "")));
        OptionScores.requireEvery("no options", List.of());
        assertThatThrownBy(() -> OptionScores.requireEvery(compared, List.of(new OptionScore("primary", 80, ""))))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("alt-split");
    }
}
