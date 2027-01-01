package com.davidparry.factory.admin;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.davidparry.factory.adapter.assurance.Assurance;
import com.davidparry.factory.adapter.assurance.AssuranceBoard;
import com.davidparry.factory.domain.assurance.SecurityRating;
import com.davidparry.factory.domain.assurance.SecurityReport;
import com.davidparry.factory.domain.improvement.Finding;
import com.davidparry.factory.domain.improvement.FindingStore;
import com.davidparry.factory.domain.memory.MemoryCodec;
import com.davidparry.factory.domain.memory.MemoryStore;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.run.RunBoard;

/**
 * The assurance an admin reads: a run's security rating, the findings kept across runs, and a
 * security review of one repository on its own.
 */
@RestController
@RequestMapping("/api/admin")
public class AssuranceController {

    private final Assurance assurance;

    private final FindingStore findings;

    private final MemoryStore memory;

    private final MemoryCodec codec;

    public AssuranceController(Assurance assurance, FindingStore findings, MemoryStore memory, MemoryCodec codec) {
        this.assurance = assurance;
        this.findings = findings;
        this.memory = memory;
        this.codec = codec;
    }

    /** The security rating of one run, from the checkpoints it has passed. */
    @GetMapping("/runs/{work}/security")
    public Rating security(@PathVariable String work) {
        RunBoard board = new RunBoard(this.memory, this.codec, new WorkId(work));
        List<SecurityReport> reports = board.attempts().stream()
                .filter(attempt -> com.davidparry.factory.domain.agent.AgentId.SECURITY_REVIEW.value()
                        .equals(attempt.attempt().agent()) && attempt.attempt().succeeded())
                .map(attempt -> AssuranceBoard.report(board, attempt)).toList();
        SecurityRating rating = reports.isEmpty() ? SecurityRating.of(List.of(), 0)
                : reports.getLast().rating();
        return new Rating(rating.score(), rating.grade(), rating.confidence(), rating.blocked(), reports.size());
    }

    /** Every finding kept for later runs, the most urgent first. */
    @GetMapping("/findings")
    public List<Finding> findings() {
        return this.findings.all();
    }

    /** A security review of one repository, outside any run. */
    @PostMapping("/security/review")
    public SecurityReport review(@RequestBody Review request) {
        return this.assurance.standalone(request.repository());
    }

    /** The repository to review. */
    public record Review(String repository) {
    }

    /** A run's security rating. */
    public record Rating(int score, String grade, double confidence, boolean blocked, int checkpoints) {
    }
}
