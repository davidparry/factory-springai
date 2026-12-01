/**
 * What the models behind each role can hold, accept and cost: window, output limit, the parameters
 * they take and their list prices. The context budget is computed from these, never from an
 * assumed unlimited window.
 */
@ApplicationModule(id = "model", displayName = "Models", allowedDependencies = {})
package com.davidparry.factory.domain.model;

import org.springframework.modulith.ApplicationModule;
