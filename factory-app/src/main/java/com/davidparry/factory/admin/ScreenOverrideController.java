package com.davidparry.factory.admin;

import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.davidparry.factory.adapter.pass.ScreenOverride;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.run.RunResult;
import com.davidparry.factory.domain.run.Runs;

/**
 * A person overrules the texts on one work that the screen still refuses, and the run is driven
 * again. The allowance lasts for this process.
 */
@RestController
@RequestMapping("/api/admin/screen-overrides")
@CrossOrigin(origins = { "http://localhost:5173", "http://127.0.0.1:5173" })
public class ScreenOverrideController {

    private final ScreenOverride override;

    private final Runs runs;

    public ScreenOverrideController(ScreenOverride override, Runs runs) {
        this.override = override;
        this.runs = runs;
    }

    /** Allows the refused texts on {@code request.work()} and runs one pass. */
    @PostMapping
    public RunController.RunView override(@RequestBody OverrideRequest request) {
        if (request == null || request.reviewer() == null || request.reviewer().isBlank()) {
            throw new IllegalArgumentException("A reviewer needs a name");
        }
        WorkId work = new WorkId(request.work());
        if (this.runs.state(work).isEmpty()) {
            throw new AdminController.NotFound("No work " + request.work());
        }
        RunResult result = this.override.allow(work, request.reviewer());
        return RunController.view(work, result.state(), this.runs.governance(work).orElse(null));
    }

    /** The work to overrule and the person who overruled it. */
    public record OverrideRequest(String work, String reviewer) {
    }
}
