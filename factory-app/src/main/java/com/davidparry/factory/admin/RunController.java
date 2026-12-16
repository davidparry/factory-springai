package com.davidparry.factory.admin;

import java.util.List;

import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.run.IntakeMessage;
import com.davidparry.factory.domain.run.IntakePump;
import com.davidparry.factory.domain.run.RiskTier;
import com.davidparry.factory.domain.run.RunGovernance;
import com.davidparry.factory.domain.run.RunResult;
import com.davidparry.factory.domain.run.RunState;
import com.davidparry.factory.domain.run.Runs;

/**
 * Starts a run and sends the answer that resumes a waiting one. The pass runs on the caller's
 * thread. The body names the work, its status and its owner. It never includes requirement or
 * answer text.
 */
@RestController
@RequestMapping("/api/runs")
@CrossOrigin(origins = { "http://localhost:5173", "http://127.0.0.1:5173" })
public class RunController {

    private final IntakePump intake;

    private final Runs runs;

    public RunController(IntakePump intake, Runs runs) {
        this.intake = intake;
        this.runs = runs;
    }

    /** Starts {@code request.work()} with its requirements, owner and risk tier. */
    @PostMapping
    public RunView start(@RequestBody StartRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("A start needs a work id");
        }
        WorkId work = new WorkId(request.work());
        RiskTier tier = tier(request.riskTier());
        RunResult result = this.intake.accept(new IntakeMessage(work, IntakeMessage.Kind.START, request.text(),
                request.contexts(), request.owner(), tier, request.application()));
        return view(work, result);
    }

    /** Answers the questions a run waits on and drives it again from where it waits. */
    @PostMapping("/{work}/answers")
    public RunView answer(@PathVariable String work, @RequestBody AnswerRequest request) {
        WorkId id = new WorkId(work);
        String text = request == null ? "" : request.text();
        RunResult result = this.intake.accept(new IntakeMessage(id, IntakeMessage.Kind.ANSWER, text, List.of()));
        return view(id, result);
    }

    /** Where the run stands. A work with no run is not found. */
    @GetMapping("/{work}")
    public RunView status(@PathVariable String work) {
        WorkId id = new WorkId(work);
        RunState state = this.runs.state(id).orElseThrow(() -> new AdminController.NotFound("No work " + work));
        return view(id, state, this.runs.governance(id).orElse(null));
    }

    private RunView view(WorkId work, RunResult result) {
        return view(work, result.state(), this.runs.governance(work).orElse(null));
    }

    static RunView view(WorkId work, RunState state, RunGovernance governance) {
        String owner = governance == null || governance.owner().isBlank() ? null : governance.owner();
        String tier = governance == null ? null : governance.tier().code();
        return new RunView(work.value(), state.status().code(), state.reason(), owner, tier, state.contexts());
    }

    private static RiskTier tier(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        return RiskTier.parse(raw).orElseThrow(() -> new IllegalArgumentException(
                "A risk tier is low, medium or high"));
    }

    /**
     * A start. Contexts, the tier and the application may be omitted; the owner may come from the
     * deployment. {@code application} is a local directory or a public git URL.
     */
    public record StartRequest(String work, String text, List<String> contexts, String owner, String riskTier,
            String application) {
    }

    /** The answer that resumes a waiting run. */
    public record AnswerRequest(String text) {
    }

    /** One run, without its requirement or answer text. The owner and tier are absent when it recorded neither. */
    public record RunView(String work, String status, String reason, String owner, String riskTier,
            List<String> contexts) {
    }
}
