package com.davidparry.factory.domain.design;

import java.util.HashSet;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;

import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.CheckId;
import com.davidparry.factory.domain.agent.OutputGuard;
import com.davidparry.factory.domain.agent.ReasonCode;
import com.davidparry.factory.domain.agent.StepFailure;
import com.davidparry.factory.domain.agent.StepFailureException;
import com.davidparry.factory.domain.memory.BoardView;
import com.davidparry.factory.domain.memory.MemoryCodec;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.RequirementIds;

/**
 * Checks the design-risks agent's list: no risk is blank, and none is listed twice, whatever its
 * letter case or spacing. Against the board, every risk names an id a later step can trace it to,
 * as a whole word in any letter case: a component of the newest component draft, a requirement
 * that draft cites, or a requirement the newest requirements define. A board that holds none of
 * those leaves nothing to name. A list that breaks a rule fails the attempt as
 * {@code schema-invalid}.
 */
public final class RiskGuard implements OutputGuard<RiskList> {

    /** The id a pack's {@code required-checks} and a profile's rules name this guard by. */
    public static final CheckId CHECK = new CheckId("risk-guard");

    private final MemoryCodec codec;

    public RiskGuard(MemoryCodec codec) {
        this.codec = Objects.requireNonNull(codec, "codec");
    }

    @Override
    public Set<CheckId> checks() {
        return Set.of(CHECK);
    }

    /** Checks the list alone: no risk is compared with the board's ids. */
    @Override
    public RiskList verify(RiskList output) {
        Objects.requireNonNull(output, "risks");
        Set<String> seen = new HashSet<>();
        for (String risk : output.risks()) {
            if (risk.isBlank()) {
                throw rejected("a risk is blank");
            }
            if (!seen.add(risk.strip().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT))) {
                throw rejected("\"" + risk.strip() + "\" is listed more than once");
            }
        }
        return output;
    }

    /** Checks the list, then that each risk names a component or requirement id on {@code board}. */
    @Override
    public RiskList verify(RiskList output, BoardView board) {
        RiskList checked = verify(output);
        Objects.requireNonNull(board, "board");
        Set<String> ids = new TreeSet<>();
        ComponentDraft draft = DesignOutputs.newest(board, this.codec, AgentId.DESIGN_COMPONENTS, ComponentDraft.class);
        if (draft != null) {
            draft.components().forEach(component -> ids.add(component.id().strip()));
            ids.addAll(DesignOutputs.cited(draft));
        }
        ids.addAll(RequirementIds.defined(board.latest(MemoryId.REQUIREMENTS, String.class).orElse("")));
        ids.removeIf(String::isBlank);
        if (ids.isEmpty()) {
            return checked;
        }
        for (String risk : checked.risks()) {
            if (ids.stream().noneMatch(id -> names(risk, id))) {
                throw rejected("\"" + risk.strip() + "\" names no component or requirement; name one of "
                        + String.join(", ", ids));
            }
        }
        return checked;
    }

    private static boolean names(String risk, String id) {
        return Pattern.compile("(?<!\\p{Alnum})" + Pattern.quote(id) + "(?!\\p{Alnum})", Pattern.CASE_INSENSITIVE)
                .matcher(risk).find();
    }

    private static StepFailureException rejected(String detail) {
        return new StepFailureException(new StepFailure.Semantic(ReasonCode.SCHEMA_INVALID, detail));
    }
}
