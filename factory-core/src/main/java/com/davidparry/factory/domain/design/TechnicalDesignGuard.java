package com.davidparry.factory.domain.design;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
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
import com.davidparry.factory.domain.memory.MemoryEntry;
import com.davidparry.factory.domain.memory.MemoryId;

/**
 * Checks the technical design. New requirements are optional; any supplied need a title, a story,
 * and a distinct given, when and then. Against the board, every change must cite a requirement id
 * the newest component draft cites, and an open choice the survey already settled is refused.
 * A design that breaks a rule fails the attempt as {@code schema-invalid}.
 */
public final class TechnicalDesignGuard implements OutputGuard<TechnicalDesign> {

    /** The id a pack's {@code required-checks} and a profile's rules name this guard by. */
    public static final CheckId CHECK = new CheckId("technical-design-guard");

    private static final Pattern CRITERION_LABEL = Pattern.compile(
            "(?iU)^(?:[-*•]\\s*|\\d+[.)]\\s*|AC-\\d+\\s*[:.)-]\\s*)+");

    private static final Pattern CLAUSE_PUNCTUATION = Pattern.compile("(?U)[,;:.!?]+(?=\\s|$)");

    private static final Pattern SPACING = Pattern.compile("(?U)\\s+");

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
        List<String> criteria = new ArrayList<>();
        for (TechnicalDesign.Requirement requirement : output.requirements()) {
            if (requirement.title().isBlank() || requirement.story().isBlank() || requirement.given().isBlank()
                    || requirement.when().isBlank() || requirement.then().isBlank()) {
                throw rejected("a technical requirement needs a title, a story, a given, a when and a then");
            }
            criteria.add(TechnicalDesign.criterion(requirement.given(), requirement.when(), requirement.then()));
        }
        verifyDistinctCriteria(criteria, Map.of());
        return output;
    }

    /**
     * Checks proposed criteria against each other and against the actual requirements the checkout
     * already holds. Compare the whole scenario, so a different condition or outcome stays distinct.
     */
    public static void verifyDistinctCriteria(List<String> proposed, Map<String, String> criterionToRequirement) {
        if (proposed.isEmpty()) {
            return;
        }
        Map<String, String> held = new HashMap<>();
        criterionToRequirement.forEach((criterion, id) -> held.putIfAbsent(criterionKey(criterion), id));
        Set<String> seen = new HashSet<>();
        for (String criterion : proposed) {
            String key = criterionKey(criterion);
            String id = held.get(key);
            if (id != null) {
                throw rejected("a technical criterion repeats " + id + "; cite the existing requirement instead");
            }
            if (!seen.add(key)) {
                throw rejected("the technical proposal repeats a criterion; state each obligation once");
            }
        }
    }

    private static String criterionKey(String criterion) {
        String text = CRITERION_LABEL.matcher(criterion.strip()).replaceFirst("").toLowerCase(Locale.ROOT);
        // Keep operators, signs and punctuation within tokens: <0 and >0 are different conditions.
        return SPACING.matcher(CLAUSE_PUNCTUATION.matcher(text).replaceAll("")).replaceAll(" ").strip();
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
