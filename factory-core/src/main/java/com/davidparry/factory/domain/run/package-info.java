/**
 * A work's run, from intake to completion, as the factory's ports see it. {@link Runs} starts,
 * answers and reads runs, which execute as Embabel agent processes; {@link IntakePump} feeds it the
 * messages {@link RunIntake} delivers. Before any agent reads a requirements text or a person's
 * answer, the input screen checks it, reporting each {@link ScreenDecision} to a
 * {@link ScreenListener}, and a refusal escalates the run. {@link KillSwitch} stops runs in this
 * process, and a start records its owner and risk tier. The other ports are {@link RunNotice} for
 * status changes, {@link RunArchive} for a completed run, {@link SecretSource} for secrets, and the
 * human types that hold a run for a person's decision.
 */
@ApplicationModule(id = "run", displayName = "Runs", allowedDependencies = { "memory" })
package com.davidparry.factory.domain.run;

import org.springframework.modulith.ApplicationModule;
