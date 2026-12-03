/**
 * What the factory's agents are and what a person's rules ask of them: agent ids and steps, the
 * record of each try, the reasons a try fails, and the rules that hold a run for a person's review
 * or decision. The agents themselves run on Embabel, in the adapters.
 */
@ApplicationModule(id = "agent", displayName = "Agents", allowedDependencies = {})
package com.davidparry.factory.domain.agent;

import org.springframework.modulith.ApplicationModule;
