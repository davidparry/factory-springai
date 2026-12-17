package com.davidparry.factory.domain.readiness;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;

import com.davidparry.factory.domain.agent.CheckId;
import com.davidparry.factory.domain.agent.OutputGuard;
import com.davidparry.factory.domain.agent.ReasonCode;
import com.davidparry.factory.domain.agent.StepFailure;
import com.davidparry.factory.domain.agent.StepFailureException;
import com.davidparry.factory.domain.memory.BoardView;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.RequirementIds;

/**
 * Checks the catalog agent's reply before anything of it is written. The guard does not read the
 * spec server's findings or its verdict on the ask, and nothing here compares the criteria with the
 * person's request, so a behavior the reply leaves out is not a failure. The catalog runs only on a
 * story readiness found READY, so a draft needs a criterion, or an overlap when every behavior of
 * the request is already in the catalog. Every criterion needs text and at least one scenario, read
 * as {@link SpecDocument#drafted} splits it, and each scenario has to name a given, a when and a
 * then, as the spec server requires. No scenario may be stated twice in the reply, whatever its case,
 * spacing or punctuation. Each criterion is posted under the id {@link CatalogDraft#ids()} gives it,
 * and no two may share one. Against the board, a criterion that names an id the requirements already
 * define refines that criterion. A criterion that names none is numbered by its position, and that
 * number must not be one the requirements already define for other text. A scenario that a
 * requirement the catalog held when the step began already states is a duplicate, which the reply
 * reports as an overlap instead. An overlap names a requirement that was in the catalog when the
 * step began, and is given that requirement's title and file; one that names another is refused
 * with the first ten ids the catalog held, or with the word that it held none, so the person who
 * reads the refusal sees whether anything was there to repeat. An overlap that names the person's
 * request itself, by its whole text or by one of its lines, is left out when the criteria state each
 * scenario it names: the request is what the step writes, not a requirement it repeats. One that
 * names no scenario, or one no criterion states, is refused, so no behavior of the request is
 * dropped unwritten. A draft that breaks a rule fails the attempt as {@code schema-invalid}.
 */
public final class CatalogGuard implements OutputGuard<CatalogDraft> {

    /** The id a pack's {@code required-checks} and a profile's rules name this guard by. */
    public static final CheckId CHECK = new CheckId("catalog-guard");

    private static final int HELD_SHOWN = 10;

    private final Function<BoardView, List<SpecDocument.Entry>> existing;

    /** A guard for a catalog that held nothing when the step began, so it takes no overlap. */
    public CatalogGuard() {
        this(board -> List.of());
    }

    /** {@code existing} gives the requirements the catalog held when the step began on a board. */
    public CatalogGuard(Function<BoardView, List<SpecDocument.Entry>> existing) {
        this.existing = Objects.requireNonNull(existing, "existing");
    }

    @Override
    public Set<CheckId> checks() {
        return Set.of(CHECK);
    }

    /** Checks the draft alone: its ids are not compared with the requirements or the catalog. */
    @Override
    public CatalogDraft verify(CatalogDraft output) {
        Objects.requireNonNull(output, "draft");
        if (output.criteria().isEmpty() && output.overlaps().isEmpty()) {
            throw rejected("a READY story needs at least one criterion, or an overlap for each behavior the "
                    + "catalog already holds");
        }
        List<String> ids = output.ids();
        Set<String> seen = new HashSet<>();
        Map<String, String> stated = new HashMap<>();
        for (int index = 0; index < ids.size(); index++) {
            String id = ids.get(index);
            CatalogDraft.Criterion criterion = output.criteria().get(index);
            if (criterion.text() == null || criterion.text().isBlank()) {
                throw rejected(id + " has no text");
            }
            if (!seen.add(id)) {
                throw rejected(id + " is the id of more than one criterion; give each its own");
            }
            List<String> scenarios = scenarios(criterion);
            if (scenarios.isEmpty()) {
                throw rejected(id + " states no scenario apart from its story; put each scenario on a line of its "
                        + "own, written Given, When, Then");
            }
            for (int number = 1; number <= scenarios.size(); number++) {
                String scenario = scenarios.get(number - 1);
                if (!SpecDocument.phrased(scenario)) {
                    throw rejected(id + " scenario " + number + " does not name a Given, a When and a Then, which "
                            + "the spec server requires of each");
                }
                String earlier = stated.putIfAbsent(key(scenario), id);
                if (earlier != null) {
                    throw rejected(earlier.equals(id) ? id + " states one scenario twice; state each behavior once"
                            : id + " repeats a scenario " + earlier + " states; state each behavior once");
                }
            }
        }
        for (CatalogDraft.Overlap overlap : output.overlaps()) {
            if (overlap.requirement() == null || overlap.requirement().isBlank()) {
                throw rejected("an overlap names no requirement; give the id of the requirement it repeats or "
                        + "contradicts");
            }
            String id = overlap.requirement().strip();
            if (overlap.kind() == null) {
                throw rejected("the overlap with " + id + " is neither DUPLICATE nor CONFLICT");
            }
            if (overlap.request() == null || overlap.request().isBlank()) {
                throw rejected("the overlap with " + id + " does not say what the request asks");
            }
        }
        return output;
    }

    /**
     * Checks the draft, then each numbered criterion's id against the newest requirements on
     * {@code board}, and each scenario and overlap against the catalog as it was when the step began.
     * An overlap that names the person's request itself is left out when the criteria state each
     * scenario it names, and refused otherwise.
     */
    @Override
    public CatalogDraft verify(CatalogDraft output, BoardView board) {
        CatalogDraft checked = verify(output);
        Objects.requireNonNull(board, "board");
        String requirements = board.latest(MemoryId.REQUIREMENTS, String.class).orElse("");
        Set<String> defined = RequirementIds.defined(requirements);
        List<String> ids = checked.ids();
        List<String> lines = checked.lines();
        for (int index = 0; index < ids.size(); index++) {
            String id = ids.get(index);
            if (checked.criteria().get(index).numbered() && defined.contains(id)
                    && !requirements.contains(lines.get(index))) {
                throw rejected(id + " already names other text in the requirements; give this criterion its own id");
            }
        }
        Map<String, SpecDocument.Entry> before = new HashMap<>();
        Map<String, String> held = new HashMap<>();
        for (SpecDocument.Entry entry : this.existing.apply(board)) {
            before.putIfAbsent(entry.id(), entry);
            for (String criterion : entry.criteria()) {
                held.putIfAbsent(key(criterion), entry.id());
            }
        }
        Set<String> written = new HashSet<>();
        for (int index = 0; index < ids.size(); index++) {
            for (String scenario : scenarios(checked.criteria().get(index))) {
                String holder = held.get(key(scenario));
                if (holder != null) {
                    throw rejected(ids.get(index) + " states a scenario " + holder + " already holds; report it as "
                            + "a DUPLICATE overlap with " + holder + " instead of a criterion");
                }
                written.add(key(scenario));
            }
        }
        if (checked.overlaps().isEmpty()) {
            return checked;
        }
        Set<String> asked = asked(requirements);
        List<CatalogDraft.Overlap> overlaps = new ArrayList<>();
        for (CatalogDraft.Overlap overlap : checked.overlaps()) {
            String id = overlap.requirement().strip();
            SpecDocument.Entry entry = before.get(id);
            if (entry == null && asked.contains(key(id))) {
                Set<String> named = named(overlap);
                if (named.isEmpty() || !written.containsAll(named)) {
                    throw rejected("an overlap names the request itself, not a requirement the catalog held when "
                            + "this step began; write each of its behaviors as a criterion");
                }
                continue;
            }
            if (entry == null) {
                throw rejected(id + " was not in the catalog when this step began, which held " + held(before.keySet())
                        + "; an overlap names a requirement list_requirements showed before anything was written");
            }
            overlaps.add(new CatalogDraft.Overlap(id, overlap.kind(), overlap.request().strip(), entry.title(),
                    entry.file()));
        }
        return new CatalogDraft(checked.criteria(), overlaps);
    }

    /** The scenarios {@code overlap} states in its requirement and its request, as {@link #key} reads them. */
    private static Set<String> named(CatalogDraft.Overlap overlap) {
        Set<String> named = new HashSet<>();
        for (String text : List.of(overlap.requirement(), overlap.request())) {
            for (String scenario : scenarios(new CatalogDraft.Criterion(null, text))) {
                if (SpecDocument.phrased(scenario)) {
                    named.add(key(scenario));
                }
            }
        }
        return named;
    }

    /** The request on the board as a whole and each of its lines, as {@link #key} reads them. */
    private static Set<String> asked(String requirements) {
        Set<String> asked = new HashSet<>();
        asked.add(key(requirements));
        for (String line : requirements.split("\\R")) {
            asked.add(key(line));
        }
        asked.remove("");
        return asked;
    }

    /** The scenarios the catalog step writes for {@code criterion}, each one acceptance criterion. */
    private static List<String> scenarios(CatalogDraft.Criterion criterion) {
        return SpecDocument.drafted(List.of(criterion)).getFirst().criteria();
    }

    /** {@code scenario} without case, spacing or punctuation, so a restatement is found. */
    private static String key(String scenario) {
        return scenario.toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{N}]+", " ").strip();
    }

    /** The first {@value #HELD_SHOWN} ids the catalog held and how many more, or that it held none. */
    private static String held(Set<String> ids) {
        if (ids.isEmpty()) {
            return "no requirement";
        }
        List<String> sorted = ids.stream().sorted().toList();
        String shown = String.join(", ", sorted.subList(0, Math.min(HELD_SHOWN, sorted.size())));
        return sorted.size() > HELD_SHOWN ? shown + " and " + (sorted.size() - HELD_SHOWN) + " more" : shown;
    }

    private static StepFailureException rejected(String detail) {
        return new StepFailureException(new StepFailure.Semantic(ReasonCode.SCHEMA_INVALID, detail));
    }
}
