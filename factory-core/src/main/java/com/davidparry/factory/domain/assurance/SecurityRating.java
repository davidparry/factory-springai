package com.davidparry.factory.domain.assurance;

import java.util.List;

/**
 * A security rating from 0 to 100. It starts at 100 and loses each finding's {@link Severity#weight()}.
 * While a critical finding is open it is at most {@link #CRITICAL_CAP}. Confidence is reported beside
 * the score and does not change it.
 */
public record SecurityRating(int score, String grade, double confidence, boolean blocked) {

    public static final int CRITICAL_CAP = 39;

    public static SecurityRating of(List<SecurityFinding> findings, double confidence) {
        int lost = findings.stream().mapToInt(finding -> finding.level().weight()).sum();
        boolean blocked = findings.stream().anyMatch(SecurityFinding::critical);
        int score = Math.clamp(100 - lost, 0, blocked ? CRITICAL_CAP : 100);
        return new SecurityRating(score, grade(score), Math.clamp(confidence, 0.0, 1.0), blocked);
    }

    static String grade(int score) {
        return String.valueOf("FFFFFDCBAAA".charAt(score / 10));
    }
}
