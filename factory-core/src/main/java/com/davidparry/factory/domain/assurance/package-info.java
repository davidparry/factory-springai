/**
 * How the factory assures its own work: the scored {@link Assessment} every judge and reviewer
 * returns, whose acceptance code computes; the {@link SecurityReview} and the {@link SecurityRating}
 * computed from its findings; the {@link Selection} among proposed alternatives; and the
 * {@link Violation} runtime checks record. It depends on no other module, so every review can carry
 * an assessment.
 */
@ApplicationModule(id = "assurance", displayName = "Assurance", allowedDependencies = {})
package com.davidparry.factory.domain.assurance;

import org.springframework.modulith.ApplicationModule;
