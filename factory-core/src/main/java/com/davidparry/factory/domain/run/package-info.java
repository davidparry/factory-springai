/**
 * A work's run, from intake to completion. A {@link RunDriver} drives each pass: readiness, with
 * clarification rounds until the requirements are ready, then design and traceability, within the
 * run's {@link RunLimits}, keeping the run's status on the board so that calling it again resumes the
 * run. When a pass starts, the {@link PromptScreen} checks the requirements and every answer a person
 * gave, and a refusal escalates the run. A reviewer can allow that text, and a run escalated for a
 * screen reason is driven again. {@link KillSwitch} stops the next step, and a start records its
 * owner and risk tier. {@link LeasedRunDriver} lets one pass of a work run at a time, holding the
 * work's turn in {@link PassLocks}. Its ports are {@link RunIntake} and {@link RunNotice} for
 * messages, {@link RunArchive} for a completed run's board, {@link SecretSource} for secrets,
 * {@link ScreenModel} for the model the screen asks about that text, and {@link RunObserver} for
 * metrics and traces; {@link RunMemory} draws on memory contexts at the first start and adds to
 * them at completion.
 */
@ApplicationModule(id = "run", displayName = "Runs",
        allowedDependencies = { "agent", "delivery", "longterm", "memory" })
package com.davidparry.factory.domain.run;

import org.springframework.modulith.ApplicationModule;
