package com.davidparry.factory.admin;

import java.util.List;

import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.davidparry.factory.domain.memory.MemoryCodec;
import com.davidparry.factory.domain.memory.MemoryStore;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.run.IntakeMessage;
import com.davidparry.factory.domain.run.IntakePump;
import com.davidparry.factory.domain.run.RiskTier;
import com.davidparry.factory.domain.run.RunBoard;
import com.davidparry.factory.domain.run.RunGovernance;
import com.davidparry.factory.domain.run.RunResult;
import com.davidparry.factory.domain.run.RunState;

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

    private final MemoryStore boards;

    private final MemoryCodec codec;

    public RunController(IntakePump intake, MemoryStore boards, MemoryCodec codec) {
        this.intake = intake;
        this.boards = boards;
        this.codec = codec;
    }

    /** Starts {@code request.work()} with its requirements, owner and risk tier. */
    @PostMapping
    public RunView start(@RequestBody StartRequest request) {
        WorkId work = new WorkId(request.work());
        RiskTier tier = tier(request.riskTier());
        RunResult result = this.intake.accept(new IntakeMessage(work, IntakeMessage.Kind.START, request.text(),
                request.contexts(), request.owner(), tier, request.application()));
        return view(work, result);
    }

    /** Appends an answer and runs one pass, which resumes a run that was waiting. */
    @PostMapping("/{work}/answers")
    public RunView answer(@PathVariable String work, @RequestBody AnswerRequest request) {
        WorkId id = new WorkId(work);
        RunResult result = this.intake.accept(new IntakeMessage(id, IntakeMessage.Kind.ANSWER, request.text(),
                List.of()));
        return view(id, result);
    }

    /** Where the run stands. A work with no board is not found. */
    @GetMapping("/{work}")
    public RunView status(@PathVariable String work) {
        WorkId id = new WorkId(work);
        RunBoard board = new RunBoard(this.boards, this.codec, id);
        RunState state = board.state().orElseThrow(() -> new AdminController.NotFound("No work " + work));
        return RunView.of(id, state, board.governance().orElse(null));
    }

    private RunView view(WorkId work, RunResult result) {
        return RunView.of(work, result.state(),
                new RunBoard(this.boards, this.codec, work).governance().orElse(null));
    }

    private static RiskTier tier(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        return RiskTier.parse(raw).orElseThrow(() -> new IllegalArgumentException(
                "A risk tier is low, medium or high"));
    }

    /**
     * A start. Contexts, the tier and the application locator may be omitted; the owner may come
     * from the deployment. The locator is a local directory or a public https URL.
     */
    public record StartRequest(String work, String text, List<String> contexts, String owner, String riskTier,
            String application) {

        /** A start that names no application. */
        public StartRequest(String work, String text, List<String> contexts, String owner, String riskTier) {
            this(work, text, contexts, owner, riskTier, null);
        }
    }

    /** The answer that resumes a waiting run. */
    public record AnswerRequest(String text) {
    }

    /**
     * One run, without its requirement or answer text. The owner and tier are absent when the board
     * was written before they were recorded.
     */
    public record RunView(String work, String status, String reason, String owner, String riskTier,
            List<String> contexts) {

        /** Where {@code state} left the work, with the owner and tier when {@code governance} has them. */
        static RunView of(WorkId work, RunState state, RunGovernance governance) {
            String owner = governance == null || governance.owner().isBlank() ? null : governance.owner();
            String tier = governance == null ? null : governance.tier().code();
            return new RunView(work.value(), state.status().code(), state.reason(), owner, tier, state.contexts());
        }
    }
}
