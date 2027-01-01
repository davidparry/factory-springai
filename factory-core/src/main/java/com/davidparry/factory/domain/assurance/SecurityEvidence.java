package com.davidparry.factory.domain.assurance;

import java.util.List;

/**
 * What code found about a repository's security before any model read it.
 *
 * @param summary the facts gathered: dependencies, configuration, authentication, logging and exposure
 * @param findings the weaknesses code itself established
 */
public record SecurityEvidence(String summary, List<SecurityFinding> findings) {

    public static final SecurityEvidence NONE = new SecurityEvidence("", List.of());

    public SecurityEvidence {
        summary = Texts.of(summary);
        findings = Texts.of(findings);
    }
}
