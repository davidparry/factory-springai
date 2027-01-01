package com.davidparry.factory.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * {@code factory.assurance.security-review}: whether a critical fix proposal is accepted as the
 * first requirement without a person. On unless set otherwise. The run auto-approves only when this
 * and the {@code security.review} pack's {@code auto-approve} are both true.
 */
@ConfigurationProperties("factory.assurance.security-review")
public record SecurityReviewProperties(Boolean autoApprove) {

    /** Whether Spring accepts a critical proposal without a person; true when the key is omitted. */
    public boolean on() {
        return this.autoApprove == null || this.autoApprove;
    }
}
