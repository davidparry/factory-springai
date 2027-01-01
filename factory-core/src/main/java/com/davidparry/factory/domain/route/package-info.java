/**
 * The rules a run's route follows: the {@link RouteSteps} every run walks, in order, and the
 * {@link RouteRules} that decide where a review, a failed build or a security finding sends it.
 */
@ApplicationModule(id = "route", displayName = "Route",
        allowedDependencies = { "agent", "assurance", "delivery", "design", "run", "testing" })
package com.davidparry.factory.domain.route;

import org.springframework.modulith.ApplicationModule;
