package com.davidparry.factory.admin;

import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.davidparry.factory.domain.memory.MemoryCodec;
import com.davidparry.factory.domain.memory.MemoryStore;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.run.RunBoard;
import com.davidparry.factory.domain.run.RunGovernance;
import com.davidparry.factory.domain.run.RunResult;
import com.davidparry.factory.domain.run.ScreenOverride;

/**
 * A person overrules the texts on one work that the screen still refuses, and the run is driven
 * again. The allowance lasts for this process.
 */
@RestController
@RequestMapping("/api/admin/screen-overrides")
@CrossOrigin(origins = { "http://localhost:5173", "http://127.0.0.1:5173" })
public class ScreenOverrideController {

    private final ScreenOverride override;

    private final MemoryStore boards;

    private final MemoryCodec codec;

    public ScreenOverrideController(ScreenOverride override, MemoryStore boards, MemoryCodec codec) {
        this.override = override;
        this.boards = boards;
        this.codec = codec;
    }

    /** Allows the refused texts on {@code request.work()} and runs one pass. */
    @PostMapping
    public RunController.RunView override(@RequestBody OverrideRequest request) {
        if (request == null || request.reviewer() == null || request.reviewer().isBlank()) {
            throw new IllegalArgumentException("A reviewer needs a name");
        }
        WorkId work = new WorkId(request.work());
        if (new RunBoard(this.boards, this.codec, work).state().isEmpty()) {
            throw new AdminController.NotFound("No work " + request.work());
        }
        RunResult result = this.override.allow(work, request.reviewer());
        RunGovernance governance = new RunBoard(this.boards, this.codec, work).governance().orElse(null);
        String owner = governance == null || governance.owner().isBlank() ? null : governance.owner();
        String tier = governance == null ? null : governance.tier().code();
        return new RunController.RunView(work.value(), result.status().code(), result.reason(), owner, tier,
                result.state().contexts());
    }

    /** The work to overrule and the person who overruled it. */
    public record OverrideRequest(String work, String reviewer) {
    }
}
