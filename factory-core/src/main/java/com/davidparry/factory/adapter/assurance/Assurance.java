package com.davidparry.factory.adapter.assurance;

import java.util.ArrayList;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import com.davidparry.factory.domain.agent.AgentCatalog;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AgentPack;
import com.davidparry.factory.domain.agent.AgentSession;
import com.davidparry.factory.domain.agent.ReasonCode;
import com.davidparry.factory.domain.agent.StepFailure;
import com.davidparry.factory.domain.agent.StepFailureException;
import com.davidparry.factory.domain.agent.ToolId;
import com.davidparry.factory.domain.assurance.Assured;
import com.davidparry.factory.domain.assurance.SecurityBrief;
import com.davidparry.factory.domain.assurance.SecurityEvidence;
import com.davidparry.factory.domain.assurance.SecurityFinding;
import com.davidparry.factory.domain.assurance.SecurityReport;
import com.davidparry.factory.domain.assurance.SecurityReview;
import com.davidparry.factory.domain.assurance.SecurityReviewPolicy;
import com.davidparry.factory.domain.assurance.SecurityScanner;
import com.davidparry.factory.domain.assurance.Violation;
import com.davidparry.factory.domain.memory.MemoryCodec;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.run.PromptScreen;
import com.davidparry.factory.domain.run.RunBoard;

/**
 * Assurance as a run and the admin API use it: it marks new runs, runs the Security Agent at each
 * checkpoint and on its own, and keeps what runtime checks and failed gates found.
 */
public class Assurance {

    /** The most security requirements carried into later prompts. */
    static final int REQUIREMENTS = 12;

    private static final Set<ReasonCode> REFUSED = EnumSet.copyOf(JudgeGate.REFUSED);

    private final AgentCatalog catalog;

    private final MemoryCodec codec;

    private final PromptScreen screen;

    private final Lessons lessons;

    private final AssuranceListener listener;

    private final SecurityScanner scanner;

    /** Assurance that marks no run and reviews nothing, for a driver built without it. */
    public static final Assurance NONE = new Assurance(null, null, null, null, null, null, "");

    private final String permissions;

    private final boolean autoApprove;

    public Assurance(AgentCatalog catalog, MemoryCodec codec, PromptScreen screen, Lessons lessons,
            AssuranceListener listener, SecurityScanner scanner, String permissions) {
        this(catalog, codec, screen, lessons, listener, scanner, permissions, true);
    }

    public Assurance(AgentCatalog catalog, MemoryCodec codec, PromptScreen screen, Lessons lessons,
            AssuranceListener listener, SecurityScanner scanner, String permissions, boolean autoApprove) {
        this.catalog = catalog;
        this.codec = codec;
        this.screen = screen;
        this.lessons = lessons;
        this.listener = listener;
        this.scanner = scanner;
        this.permissions = permissions;
        this.autoApprove = autoApprove;
    }

    /** Whether a critical proposal is accepted as the first requirement without a person. */
    public boolean autoApprove() {
        return this.autoApprove;
    }

    /** The factory's own agent and tool permissions, as the baseline reads them. */
    public static String permissions(List<AgentPack> packs) {
        return "Factory agents and the tools they hold (no agent holds a tool that writes a repository or runs a "
                + "command; the factory applies and verifies every write itself):\n"
                + packs.stream().map(pack -> pack.id() + " [" + pack.modelRole() + "]: "
                        + pack.tools().stream().map(ToolId::value).collect(Collectors.joining(", "))
                        + (pack.mcpTools().isEmpty() ? "" : " mcp " + pack.mcpTools()))
                        .collect(Collectors.joining("\n"));
    }

    /** Assurance whose reviews return what {@code review} says and record nothing, for a test of the steps. */
    public static Assurance returning(java.util.function.BiFunction<String, SecurityEvidence, SecurityReport> review) {
        return new Assurance(null, null, null, null, null, null, "") {
            @Override
            public SecurityReport review(RunBoard board, AgentSession session, String checkpoint,
                    SecurityEvidence evidence, java.util.List<String> required, String subject) {
                return review.apply(checkpoint, evidence);
            }
        };
    }

    public void begin(RunBoard board) {
        if (this != NONE) {
            AssuranceBoard.record(board, this.codec, Assured.CURRENT);
            AssuranceBoard.record(board, this.codec, new SecurityReviewPolicy(this.autoApprove));
        }
    }

    /**
     * Reviews {@code subject} at {@code checkpoint}. Findings code made stand whatever the model
     * says. Outside the comparison of alternatives every finding concerns the whole change.
     */
    public SecurityReport review(RunBoard board, AgentSession session, String checkpoint, SecurityEvidence evidence,
            List<String> required, String subject) {
        String facts = SecurityReport.BASELINE.equals(checkpoint) ? evidence.summary() + "\n\n" + this.permissions
                : evidence.summary();
        SecurityReport report = assess(session, new SecurityBrief(checkpoint, facts, evidence.findings(), required,
                subject, this.autoApprove));
        this.lessons.reviewed(Lessons.scope(board), board.work().value(), report);
        return report;
    }

    /** Reviews one repository outside any run. */
    public SecurityReport standalone(String repository) {
        if (this == NONE) {
            throw new IllegalStateException("Assurance is off");
        }
        SecurityEvidence evidence = this.scanner.scan(repository);
        SecurityReport report = assess(new AgentSession(new WorkId("security-" + UUID.randomUUID())),
                new SecurityBrief(SecurityReport.STANDALONE, evidence.summary(), evidence.findings(), List.of(),
                        "The repository " + repository + " as it stands.", this.autoApprove));
        this.lessons.reviewed(repository, "", report);
        return report;
    }

    SecurityReport assess(AgentSession session, SecurityBrief brief) {
        screened(brief.evidence() + "\n" + brief.subject(), "the security evidence");
        SecurityReview reply = this.catalog.require(AgentId.SECURITY_REVIEW, SecurityBrief.class, SecurityReview.class)
                .run(brief, session);
        if (reply == null || reply.summary().isEmpty()) {
            throw new StepFailureException(new StepFailure.Semantic(ReasonCode.SCHEMA_INVALID,
                    "the security review needs a summary"));
        }
        screened(reply.toString(), "the security review");
        List<SecurityFinding> findings = new ArrayList<>(reply.findings());
        if (!SecurityReport.ALTERNATIVES.equals(brief.checkpoint())) {
            findings.replaceAll(found -> new SecurityFinding(found.area(), found.severity(), found.title(),
                    found.evidence(), found.remediation(), ""));
        }
        SecurityReview merged = new SecurityReview(reply.summary(), reply.confidence(), findings,
                reply.requirements().stream().limit(REQUIREMENTS).toList(), reply.options(), reply.proposals())
                .with(brief.known());
        if (merged.rejected() && merged.proposals().isEmpty()) {
            throw new StepFailureException(new StepFailure.Semantic(ReasonCode.SCHEMA_INVALID,
                    "a rejection needs a proposal"));
        }
        SecurityReport report = SecurityReport.of(brief.checkpoint(), merged);
        this.listener.reviewed(report);
        return report;
    }

    private void screened(String text, String what) {
        this.screen.inspect(text).filter(REFUSED::contains).ifPresent(refused -> {
            throw new StepFailureException(new StepFailure.Fatal(refused, "the screen refused " + what));
        });
    }

    public void violated(RunBoard board, String agent, Violation violation) {
        if (this == NONE) {
            return;
        }
        AssuranceBoard.record(board, this.codec, violation);
        this.listener.violated(violation);
        this.lessons.violated(board.work(), agent, violation);
    }

    public void failed(RunBoard board, String agent, String reason) {
        if (this != NONE) {
            this.lessons.failed(board.work(), agent, reason);
        }
    }
}
