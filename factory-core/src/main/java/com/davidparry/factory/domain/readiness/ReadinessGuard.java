package com.davidparry.factory.domain.readiness;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

import com.davidparry.factory.domain.agent.CheckId;
import com.davidparry.factory.domain.agent.OutputGuard;
import com.davidparry.factory.domain.agent.ReasonCode;
import com.davidparry.factory.domain.memory.BoardView;
import com.davidparry.factory.domain.memory.MemoryEntry;
import com.davidparry.factory.domain.memory.MemoryId;

/**
 * Rules the judge cannot override from the prompt. When the requirements, the answers, and the
 * client id's mapped projects name no public https repository, the first missing item is
 * {@link #REPOSITORY_MISSING} and READY becomes NEEDS_CLARIFICATION,
 * {@link ReasonCode#REPOSITORY_REQUIRED}. When one of them does name a repository, a verdict that
 * asks for a repository URL anyway loses that question, {@link ReasonCode#REPOSITORY_KNOWN}, and
 * becomes READY when it had nothing else to ask. A READY verdict also becomes
 * NEEDS_CLARIFICATION when it cites no acceptance criterion,
 * {@link ReasonCode#READY_WITHOUT_CITATION}, or when the newest requirements on the board hold
 * criteria that contradict each other in a form {@link CriteriaConflicts} reads,
 * {@link ReasonCode#CONTRADICTORY_CRITERIA}. A question about how to build the request, such as an
 * endpoint or a status code, is taken out, {@link ReasonCode#DESIGN_DEFERRED}. When that was all
 * the verdict still asked, and the business behavior is already stated, the verdict is READY so
 * the catalog writes those requirements. A request for a different product is left as a question.
 * The downgraded verdict lists what it is missing. A READY verdict that cites any criterion keeps
 * its status: the guard checks that the list is not empty, not that a cited criterion is in the
 * requirements or supports READY.
 */
public final class ReadinessGuard implements OutputGuard<ReadinessVerdict> {

    /** The id a pack's {@code required-checks} and a profile's rules name this guard by. */
    public static final CheckId CHECK = new CheckId("readiness-guard");

    private final ProjectCatalog projects;

    static final String CITATION_MISSING = "cited acceptance criterion";

    /** The question a round asks before any other when no repository URL is on the board. */
    public static final String REPOSITORY_MISSING = "the public https repository URL or URLs to check out";

    /** A guard that does not consult a client server. */
    public ReadinessGuard() {
        this(board -> List.of());
    }

    /** {@code projects} are the URLs {@code repositories_for_client} returned for the work's client id. */
    public ReadinessGuard(ProjectCatalog projects) {
        this.projects = Objects.requireNonNull(projects, "projects");
    }

    @Override
    public Set<CheckId> checks() {
        return Set.of(CHECK);
    }

    /** The citation rule alone, for a caller without a board. */
    @Override
    public ReadinessVerdict verify(ReadinessVerdict output) {
        return cited(output).output();
    }

    @Override
    public ReadinessVerdict verify(ReadinessVerdict output, BoardView board) {
        return check(output, board).output();
    }

    @Override
    public Checked<ReadinessVerdict> check(ReadinessVerdict output, BoardView board) {
        Checked<ReadinessVerdict> business = business(output, board);
        Checked<ReadinessVerdict> repositories = repositories(business.output(), board);
        if (repositories.output().status() != ReadinessStatus.READY) {
            return also(business, repositories);
        }
        return also(also(business, repositories), criteria(repositories.output(), board));
    }

    /**
     * Design questions are not asked at this step. When they were the only thing missing, and the
     * verdict already cites the business behavior, or the requirements state it, the verdict is
     * READY and the catalog writes those requirements.
     */
    private static Checked<ReadinessVerdict> business(ReadinessVerdict output, BoardView board) {
        if (output.status() == null) {
            return new Checked<>(output, List.of());
        }
        List<String> missing = new ArrayList<>();
        boolean dropped = false;
        for (String item : output.missing()) {
            if (item.isBlank()) {
                continue;
            }
            if (DesignQuestions.asks(item)) {
                dropped = true;
                continue;
            }
            missing.add(item.strip());
        }
        if (!dropped) {
            return new Checked<>(output, List.of());
        }
        List<String> cited = output.criteriaChecklist();
        ReadinessStatus status = output.status();
        if (missing.isEmpty() && status == ReadinessStatus.NEEDS_CLARIFICATION) {
            status = ReadinessStatus.READY;
            if (cited.isEmpty()) {
                String text = board.latest(MemoryId.REQUIREMENTS, String.class).orElse("").strip();
                if (!text.isEmpty()) {
                    cited = List.of(text);
                }
            }
        }
        return new Checked<>(new ReadinessVerdict(status, output.confidence(), missing, cited, output.rationale()),
                List.of(ReasonCode.DESIGN_DEFERRED));
    }

    /** The citation and conflict rules, which judge a verdict once a repository is known. */
    private static Checked<ReadinessVerdict> criteria(ReadinessVerdict output, BoardView board) {
        Checked<ReadinessVerdict> cited = cited(output);
        if (cited.output().status() != ReadinessStatus.READY) {
            return cited;
        }
        List<MemoryEntry> requirements = board.entries(MemoryId.REQUIREMENTS);
        if (requirements.isEmpty()) {
            return cited;
        }
        return CriteriaConflicts.first(requirements.getLast().payload())
                .map(conflict -> downgrade(cited.output(), conflict.question(), ReasonCode.CONTRADICTORY_CRITERIA))
                .orElse(cited);
    }

    /** The verdict the later rule left, under the corrections of both, so neither repair goes unnamed. */
    private static Checked<ReadinessVerdict> also(Checked<ReadinessVerdict> earlier, Checked<ReadinessVerdict> later) {
        if (earlier.corrections().isEmpty()) {
            return later;
        }
        List<ReasonCode> corrections = new ArrayList<>(earlier.corrections());
        corrections.addAll(later.corrections());
        return new Checked<>(later.output(), List.copyOf(corrections));
    }

    private Checked<ReadinessVerdict> repositories(ReadinessVerdict output, BoardView board) {
        Objects.requireNonNull(output, "verdict");
        Objects.requireNonNull(board, "board");
        if (output.status() == null) {
            return new Checked<>(output, List.of());
        }
        if (!RepositoryUrls.in(board).isEmpty() || !this.projects.projects(board).isEmpty()) {
            return known(output);
        }
        List<String> missing = new ArrayList<>();
        missing.add(REPOSITORY_MISSING);
        for (String item : output.missing()) {
            if (!item.isBlank() && !item.strip().equalsIgnoreCase(REPOSITORY_MISSING)) {
                missing.add(item.strip());
            }
        }
        boolean changed = output.status() == ReadinessStatus.READY || !output.missing().equals(missing);
        ReadinessStatus status = output.status() == ReadinessStatus.READY ? ReadinessStatus.NEEDS_CLARIFICATION
                : output.status();
        ReadinessVerdict rewritten = new ReadinessVerdict(status, output.confidence(), missing,
                output.criteriaChecklist(), output.rationale());
        return new Checked<>(rewritten, changed ? List.of(ReasonCode.REPOSITORY_REQUIRED) : List.of());
    }

    /**
     * A repository is known, so a question asking for one is taken out: a round cannot be sent back
     * for a URL the factory holds. A verdict left with nothing to ask is READY, and the citation and
     * criteria rules then judge it as they judge any other.
     */
    private static Checked<ReadinessVerdict> known(ReadinessVerdict output) {
        List<String> missing = new ArrayList<>();
        for (String item : output.missing()) {
            if (!item.isBlank() && !asksForARepository(item)) {
                missing.add(item.strip());
            }
        }
        if (missing.equals(output.missing())) {
            return new Checked<>(output, List.of());
        }
        ReadinessStatus status = missing.isEmpty() ? ReadinessStatus.READY : output.status();
        return new Checked<>(new ReadinessVerdict(status, output.confidence(), missing, output.criteriaChecklist(),
                output.rationale()), List.of(ReasonCode.REPOSITORY_KNOWN));
    }

    /** A question for a repository URL, in whatever words the judge chose to write it. */
    private static boolean asksForARepository(String item) {
        String text = item.strip().toLowerCase(Locale.ROOT);
        return text.contains("repositor") && (text.contains("url") || text.contains("link"));
    }

    private static Checked<ReadinessVerdict> cited(ReadinessVerdict output) {
        Objects.requireNonNull(output, "verdict");
        if (output.status() == ReadinessStatus.READY && output.criteriaChecklist().isEmpty()) {
            return downgrade(output, CITATION_MISSING, ReasonCode.READY_WITHOUT_CITATION);
        }
        return new Checked<>(output, List.of());
    }

    private static Checked<ReadinessVerdict> downgrade(ReadinessVerdict output, String missing, ReasonCode rule) {
        List<String> stillMissing = new ArrayList<>(output.missing());
        if (!stillMissing.contains(missing)) {
            stillMissing.add(missing);
        }
        return new Checked<>(new ReadinessVerdict(ReadinessStatus.NEEDS_CLARIFICATION, output.confidence(),
                stillMissing, output.criteriaChecklist(), output.rationale()), List.of(rule));
    }
}
