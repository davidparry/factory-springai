package com.davidparry.factory.admin;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.davidparry.factory.domain.memory.MemoryCodec;
import com.davidparry.factory.domain.memory.MemoryStore;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.run.RunBoard;
import com.davidparry.factory.domain.run.RunResult;
import com.davidparry.factory.domain.run.ScreenOverride;

/**
 * A person overrules the texts on one work that the screen still refuses, and the run is driven
 * again. The allowance lasts for this process; the work's board records who allowed it. The
 * reviewer is the person the admin token names, whatever the request says. While the API is open,
 * as on the local profile without a token, it is the name in the request, which nothing checks.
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
    public RunController.RunView override(@RequestBody OverrideRequest request, HttpServletRequest http) {
        String reviewer = AdminTokenFilter.person(http).orElse(request.reviewer());
        if (reviewer == null || reviewer.isBlank()) {
            throw new IllegalArgumentException("A reviewer needs a name");
        }
        WorkId work = new WorkId(request.work());
        if (new RunBoard(this.boards, this.codec, work).state().isEmpty()) {
            throw new AdminController.NotFound("No work " + request.work());
        }
        RunResult result = this.override.allow(work, reviewer);
        return RunController.RunView.of(work, result.state(),
                new RunBoard(this.boards, this.codec, work).governance().orElse(null));
    }

    /**
     * The work to overrule, and while the API is open the person who overruled it; a token's person
     * stands in for {@code reviewer} otherwise.
     */
    public record OverrideRequest(String work, String reviewer) {
    }
}
