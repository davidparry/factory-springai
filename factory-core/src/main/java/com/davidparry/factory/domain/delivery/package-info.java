/**
 * Contracts for implementing reviewed RED tests: the development proposal, checkout evidence, a
 * cited judgment, and the independent build that proves the failing tests now pass. A human
 * requirements revision invalidates the previously approved design and tests.
 */
@ApplicationModule(id = "delivery", displayName = "Delivery", allowedDependencies = { "agent", "assurance", "design", "testing" })
package com.davidparry.factory.domain.delivery;

import org.springframework.modulith.ApplicationModule;
