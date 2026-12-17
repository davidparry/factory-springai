package com.davidparry.factory.domain.design;

import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;

import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.CheckId;
import com.davidparry.factory.domain.agent.OutputGuard;
import com.davidparry.factory.domain.agent.ReasonCode;
import com.davidparry.factory.domain.agent.StepFailure;
import com.davidparry.factory.domain.agent.StepFailureException;
import com.davidparry.factory.domain.memory.BoardView;
import com.davidparry.factory.domain.memory.MemoryCodec;
import com.davidparry.factory.domain.memory.MemoryEntry;
import com.davidparry.factory.domain.memory.MemoryId;

/**
 * Checks the technical design. It needs a design and at least one requirement, and every
 * requirement needs a title, a story, and a given, a when and a then. Against the board, every
 * change must cite a requirement id the newest component draft cites, and an open choice the
 * survey already settled is refused. A design that breaks a rule fails the attempt as
 * {@code schema-invalid}.
 */
public final class TechnicalDesignGuard implements OutputGuard<TechnicalDesign> {

    /** The id a pack's {@code required-checks} and a profile's rules name this guard by. */
    public static final CheckId CHECK = new CheckId("technical-design-guard");

    private final MemoryCodec codec;

    public TechnicalDesignGuard(MemoryCodec codec) {
        this.codec = Objects.requireNonNull(codec, "codec");
    }

    @Override
    public Set<CheckId> checks() {
        return Set.of(CHECK);
    }

    @Override
    public TechnicalDesign verify(TechnicalDesign output) {
        Objects.requireNonNull(output, "design");
        if (output.design().isBlank()) {
            throw rejected("the technical design is empty");
        }
        if (output.requirements().isEmpty()) {
            throw rejected("the technical design needs a requirement");
        }
        for (TechnicalDesign.Requirement requirement : output.requirements()) {
            if (requirement.title().isBlank() || requirement.story().isBlank() || requirement.given().isBlank()
                    || requirement.when().isBlank() || requirement.then().isBlank()) {
                throw rejected("a technical requirement needs a title, a story, a given, a when and a then");
            }
        }
        return output;
    }

    /** Checks citations against the draft, and open choices against the survey, when the board has them. */
    @Override
    public TechnicalDesign verify(TechnicalDesign output, BoardView board) {
        TechnicalDesign checked = verify(output);
        Objects.requireNonNull(board, "board");
        ComponentDraft draft = DesignOutputs.newest(board, this.codec, AgentId.DESIGN_COMPONENTS, ComponentDraft.class);
        if (draft == null) {
            throw rejected("the component draft is missing");
        }
        if (checked.changes().isEmpty()) {
            throw rejected("the technical design needs a change that cites the draft");
        }
        Set<String> cited = DesignOutputs.cited(draft);
        for (TechnicalDesign.Change change : checked.changes()) {
            if (!cited.contains(change.requirementId())) {
                throw rejected(change.requirementId() + " is not cited by the draft; cite one of "
                        + String.join(", ", new TreeSet<>(cited)));
            }
        }
        ApplicationSurvey survey = survey(board);
        if (survey != null) {
            for (TechnicalDesign.Decision decision : checked.openDecisions()) {
                if (survey.settles(decision.question(), decision.first(), decision.second())) {
                    throw rejected("the survey already settles \"" + decision.question() + "\"");
                }
            }
        }
        return checked;
    }

    private ApplicationSurvey survey(BoardView board) {
        String type = this.codec.typeOf(ApplicationSurvey.class);
        ApplicationSurvey found = null;
        for (MemoryEntry entry : board.written(MemoryId.SURVEY)) {
            if (type.equals(entry.type())) {
                found = this.codec.decode(entry, ApplicationSurvey.class);
            }
        }
        return found;
    }

    private static StepFailureException rejected(String detail) {
        return new StepFailureException(new StepFailure.Semantic(ReasonCode.SCHEMA_INVALID, detail));
    }
}
