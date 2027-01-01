/**
 * The testing steps after the technical design: their structured outputs, the guards that check
 * them, and the facts and runs they are judged by. {@link ProjectFacts} is how each checkout builds
 * and tests, as the spec server inspected it, and {@link TestRun} one run of a unit's tests on the
 * factory host, or the run a person has to confirm where the host cannot run them.
 * {@link TestSetupPlan} chooses a recipe for each unit with a gap, and {@link TestSetupGuard} fails a
 * choice the facts did not offer or a gap left open; {@link ScenarioDraft} is the Gherkin scenarios,
 * and {@link ScenarioGuard} fails one outside a unit's features directory, one without a Given, a
 * When and a Then, or a criterion of a requirement this run wrote that no scenario covers;
 * {@link RedTests} is the unit tests, the stubs they call and the methods they add to types that
 * exist, and {@link RedTestsGuard} fails a file outside a unit's test sources, a stub of a type that
 * already exists, or a requirement with no tagged test. {@link RedCheck} judges the factory's run of
 * those tests: RED only when every test written fails for the missing production code and no other
 * test starts failing. {@link TestingBrief} is what the three testing agents are shown.
 * {@link ArchitectureReview} is the review of what they wrote, against the requirements, the design
 * and the code that is there, shown as a {@link ReviewBrief}; {@link ArchitectureReviewGuard} fails a
 * finding that points at nothing this run wrote, cites a requirement it did not write, or names as
 * its home a type the unit does not have.
 */
@ApplicationModule(id = "testing", displayName = "Testing", allowedDependencies = { "agent", "assurance", "design", "memory" })
package com.davidparry.factory.domain.testing;

import org.springframework.modulith.ApplicationModule;
