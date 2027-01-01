package com.davidparry.factory.domain.assurance;

/**
 * Whether this run accepts a critical security proposal as the first requirement without a person.
 * Recorded when the run starts under assurance. A board without it auto-approves.
 */
public record SecurityReviewPolicy(boolean autoApprove) {
}
