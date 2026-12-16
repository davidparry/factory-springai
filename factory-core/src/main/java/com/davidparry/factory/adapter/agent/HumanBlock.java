package com.davidparry.factory.adapter.agent;

import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import org.springframework.boot.convert.DurationStyle;

import com.davidparry.factory.adapter.human.AnswerForm;
import com.davidparry.factory.adapter.human.MarkdownPage;
import com.davidparry.factory.adapter.human.SchemaOutputCheck;
import com.davidparry.factory.adapter.yaml.YamlBinding;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AskCondition;
import com.davidparry.factory.domain.agent.AskKind;
import com.davidparry.factory.domain.agent.AskRule;
import com.davidparry.factory.domain.agent.HumanOutcome;
import com.davidparry.factory.domain.agent.HumanPage;
import com.davidparry.factory.domain.agent.HumanRules;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Reads {@code agent.md}'s {@code human} block: when the run stops for a person, the page they
 * read, what they may decide, the answer form, and the inboxes the link goes to.
 *
 * <pre>
 * human:
 *   notify: [design-review]       # inboxes for every rule without its own list
 *   expires: 72h                  # how long a link stays open
 *   max-reruns: 2                 # decisions that rerun a step before the next one escalates
 *   ask:
 *     - when: always              # or confirm, failed, { tries: 3, kinds: [semantic] }, { output: &lt;schema&gt; }
 *       page: |                   # Markdown with {{work}}, {{agent}}, {{step}}, {{reason}},
 *         ...                     # {{tries}}, {{output}} and {{output/&lt;path&gt;}}
 *       outcomes: [approve, needs-info, reject]
 *       answer:
 *         properties: { ... }     # JSON Schema per field; one comment when left out
 *         required-for: { needs-info: [comment] }
 *       ui: { comment: { widget: textarea, placeholder: ..., help: ... } }
 *       notify: [team-slack]
 * </pre>
 *
 * <p>Its keys are relaxed as the rest of the front matter's are, and one nothing reads is refused,
 * but the block is read by hand, because a schema's keys, such as {@code $ref} or
 * {@code exclusiveMaximum}, must stay exactly as written. A rule that can never ask, an outcome
 * from the other side, a schema that does not compile or refers outside itself, and a placeholder
 * or field the page does not know all fail startup. The memory selector and the improvement agents
 * cannot have the block: no run waits on them.
 */
final class HumanBlock {

    static final String REVIEW_PAGE = """
            **{{agent}}** finished step **{{step}}** on **{{work}}**, and its pack asks a person to check the \
            result before the run goes on.

            {{output}}

            Choose what happens next. A note goes to the agent when the step runs again.
            """;

    static final String FAILURE_PAGE = """
            Step **{{step}}** of **{{agent}}** on **{{work}}** cannot go on by itself: **{{reason}}**, after \
            {{tries}} failed tries in a row.

            Choose what happens next. A note goes to the agent when the step runs again.
            """;

    static final String CONFIRM_PAGE = """
            **{{agent}}** wrote these requirements into the spec catalog on **{{work}}**. Design starts only \
            from requirements a person confirmed.

            {{reason}}

            Approve to confirm them, or choose needs-info and say what to change, and the step runs again.
            """;

    private static final JsonMapper JSON = JsonMapper.builder().build();

    private static final List<String> BLOCK_KEYS = List.of("ask", "notify", "expires", "max-reruns");

    private static final List<String> RULE_KEYS = List.of("when", "page", "outcomes", "answer", "ui", "notify");

    private static final List<String> WHEN_KEYS = List.of("output", "tries", "kinds");

    private static final List<String> ANSWER_KEYS = List.of("properties", "required-for");

    private static final List<String> HINT_KEYS = List.of("widget", "placeholder", "help");

    private HumanBlock() {
    }

    /** The rules {@code raw}, the {@code human} block of pack {@code id}, holds; none when it is absent. */
    static HumanRules parse(AgentId id, Object raw) {
        if (raw == null) {
            return HumanRules.none();
        }
        if (id.equals(AgentId.MEMORY_SELECTOR) || id.improvement()) {
            throw refused(id, "cannot have a human block, because no run waits on it");
        }
        Map<String, Object> block = keys(id, "human", raw, BLOCK_KEYS);
        List<String> inboxes = names(id, "human.notify", block.get("notify"));
        Duration expires = duration(id, block.get("expires"));
        int maxReruns = whole(id, "human.max-reruns", block.get("max-reruns"), HumanRules.DEFAULT_MAX_RERUNS, 0);
        if (!(block.get("ask") instanceof List<?> ask) || ask.isEmpty()) {
            throw refused(id, "needs at least one rule under human.ask");
        }
        List<AskRule> rules = new ArrayList<>();
        for (Object item : ask) {
            rules.add(rule(id, rules.size() + 1, item));
        }
        reachable(id, rules);
        return new HumanRules(rules, inboxes, expires, maxReruns);
    }

    private static AskRule rule(AgentId id, int position, Object raw) {
        String where = "human.ask[" + position + "]";
        Map<String, Object> rule = keys(id, where, raw, RULE_KEYS);
        AskCondition when = when(id, where + ".when", rule.get("when"));
        List<HumanOutcome> outcomes = outcomes(id, where + ".outcomes", rule.get("outcomes"), when.kind());
        String markdown = rule.get("page") == null ? null : rule.get("page").toString();
        if (markdown != null && markdown.isBlank()) {
            throw refused(id, "has a blank " + where + ".page; write the page, or remove the key");
        }
        try {
            String text = markdown == null ? defaultPage(when) : markdown;
            AnswerForm form = form(id, where, rule.get("answer"), rule.get("ui"), outcomes);
            HumanPage page = new HumanPage(text, MarkdownPage.compile(text), outcomes, form.schema(), form.ui());
            return new AskRule(position, when, page, names(id, where + ".notify", rule.get("notify")));
        }
        catch (IllegalArgumentException ex) {
            throw refused(id, "has an invalid " + where + ": " + ex.getMessage(), ex);
        }
    }

    private static AskCondition when(AgentId id, String where, Object raw) {
        if (raw == null) {
            throw refused(id, "needs " + where + ": always, confirm, failed, { tries: <n> } or { output: <schema> }");
        }
        if (!(raw instanceof Map<?, ?>)) {
            String word = raw.toString().strip().toLowerCase(Locale.ROOT);
            return switch (word) {
                case "always" -> new AskCondition.Always();
                case "confirm" -> new AskCondition.Confirm();
                case "failed" -> new AskCondition.Failed();
                default -> throw refused(id, "has '" + raw + "' in " + where
                        + "; use always, confirm, failed, { tries: <n> } or { output: <schema> }");
            };
        }
        Map<String, Object> when = keys(id, where, raw, WHEN_KEYS);
        if (when.containsKey("output") == when.containsKey("tries")) {
            throw refused(id, "needs exactly one of output or tries in " + where);
        }
        if (when.containsKey("output")) {
            if (when.containsKey("kinds")) {
                throw refused(id, "has kinds in " + where + ", which only a tries rule counts");
            }
            JsonNode schema = JSON.valueToTree(when.get("output"));
            try {
                return new AskCondition.Output(JSON.writeValueAsString(schema), SchemaOutputCheck.of(schema));
            }
            catch (IllegalArgumentException ex) {
                throw refused(id, "has an invalid " + where + ".output: " + ex.getMessage(), ex);
            }
        }
        int tries = whole(id, where + ".tries", when.get("tries"), 0, 1);
        Set<String> kinds = new LinkedHashSet<>(names(id, where + ".kinds", when.get("kinds")));
        if (!AskCondition.COUNTABLE.containsAll(kinds)) {
            throw refused(id, "has " + kinds + " in " + where + ".kinds; use "
                    + YamlBinding.either(AskCondition.COUNTABLE.stream().sorted().toList()));
        }
        return new AskCondition.Tries(tries, kinds);
    }

    private static List<HumanOutcome> outcomes(AgentId id, String where, Object raw, AskKind kind) {
        if (raw == null) {
            return kind.outcomes();
        }
        List<HumanOutcome> outcomes = new ArrayList<>();
        for (String name : names(id, where, raw)) {
            Optional<HumanOutcome> outcome = HumanOutcome.of(name);
            if (outcome.isEmpty() || !kind.outcomes().contains(outcome.get())) {
                throw refused(id, "has '" + name + "' in " + where + "; a " + kind.code() + " rule offers "
                        + YamlBinding.either(kind.outcomes().stream().map(HumanOutcome::code).toList()));
            }
            if (outcomes.contains(outcome.get())) {
                throw refused(id, "names " + name + " twice in " + where);
            }
            outcomes.add(outcome.get());
        }
        if (outcomes.isEmpty()) {
            throw refused(id, "has no outcomes in " + where + "; list them, or remove the key");
        }
        return outcomes;
    }

    private static AnswerForm form(AgentId id, String where, Object answer, Object ui, List<HumanOutcome> offered) {
        JsonNode properties = null;
        Map<String, List<String>> requiredFor = new LinkedHashMap<>();
        if (answer != null) {
            Map<String, Object> block = keys(id, where + ".answer", answer, ANSWER_KEYS);
            properties = block.get("properties") == null ? null : JSON.valueToTree(block.get("properties"));
            Object required = block.get("required-for");
            if (required != null) {
                if (!(required instanceof Map<?, ?> map)) {
                    throw refused(id, "needs a mapping under " + where + ".answer.required-for");
                }
                map.forEach((outcome, fields) -> requiredFor.put(String.valueOf(outcome).strip(),
                        names(id, where + ".answer.required-for." + outcome, fields)));
            }
        }
        Map<String, AnswerForm.Hint> hints = new LinkedHashMap<>();
        if (ui != null) {
            if (!(ui instanceof Map<?, ?> fields)) {
                throw refused(id, "needs a mapping under " + where + ".ui");
            }
            for (Map.Entry<?, ?> field : fields.entrySet()) {
                String name = String.valueOf(field.getKey()).strip();
                Map<String, Object> hint = keys(id, where + ".ui." + name, field.getValue(), HINT_KEYS);
                hints.put(name, new AnswerForm.Hint(string(hint.get("widget")), string(hint.get("placeholder")),
                        string(hint.get("help"))));
            }
        }
        return AnswerForm.of(offered.stream().map(HumanOutcome::code).toList(), properties, requiredFor, hints);
    }

    /**
     * Every rule must be able to ask: none after an {@code always} rule asks on a success, a second
     * {@code confirm} or {@code failed} rule never does, and a {@code tries} rule counting no more
     * kinds than an earlier one, at as many tries or more, never reaches its count first. A
     * {@code confirm} rule asks before design, not on a success, so an {@code always} rule does not
     * stand in its way.
     */
    private static void reachable(AgentId id, List<AskRule> rules) {
        AskRule always = null;
        AskRule confirm = null;
        AskRule failed = null;
        List<AskRule> tries = new ArrayList<>();
        for (AskRule rule : rules) {
            boolean confirms = rule.when() instanceof AskCondition.Confirm;
            if (rule.kind() == AskKind.REVIEW && !confirms && always != null) {
                throw unreachable(id, rule, always);
            }
            if (rule.when() instanceof AskCondition.Always) {
                always = rule;
            }
            if (confirms) {
                if (confirm != null) {
                    throw unreachable(id, rule, confirm);
                }
                confirm = rule;
            }
            if (rule.when() instanceof AskCondition.Failed) {
                if (failed != null) {
                    throw unreachable(id, rule, failed);
                }
                failed = rule;
            }
            if (rule.when() instanceof AskCondition.Tries limit) {
                for (AskRule earlier : tries) {
                    AskCondition.Tries first = (AskCondition.Tries) earlier.when();
                    if (first.kinds().containsAll(limit.kinds()) && limit.tries() >= first.tries()) {
                        throw unreachable(id, rule, earlier);
                    }
                }
                tries.add(rule);
            }
        }
    }

    private static IllegalStateException unreachable(AgentId id, AskRule rule, AskRule earlier) {
        return refused(id, "has human.ask[%d] (%s), which can never ask, because human.ask[%d] (%s) asks first"
                .formatted(rule.position(), rule.when().code(), earlier.position(), earlier.when().code()));
    }

    private static String defaultPage(AskCondition when) {
        if (when instanceof AskCondition.Confirm) {
            return CONFIRM_PAGE;
        }
        return when.kind() == AskKind.REVIEW ? REVIEW_PAGE : FAILURE_PAGE;
    }

    /**
     * {@code raw} as a mapping keyed by the names in {@code allowed}, matched the relaxed way:
     * {@code max-reruns}, {@code maxReruns} and {@code max_reruns} are one key.
     */
    private static Map<String, Object> keys(AgentId id, String where, Object raw, List<String> allowed) {
        if (!(raw instanceof Map<?, ?> map)) {
            throw refused(id, "needs a mapping under " + where);
        }
        Map<String, String> known = new LinkedHashMap<>();
        allowed.forEach(key -> known.put(relaxed(key), key));
        Map<String, Object> keys = new LinkedHashMap<>();
        List<String> unknown = new ArrayList<>();
        for (Map.Entry<?, ?> entry : map.entrySet()) {
            String written = String.valueOf(entry.getKey());
            String key = known.get(relaxed(written));
            if (key == null) {
                unknown.add(written);
            }
            else if (keys.put(key, entry.getValue()) != null) {
                throw refused(id, "sets " + key + " twice in " + where);
            }
        }
        if (!unknown.isEmpty()) {
            throw refused(id, "has unknown keys %s in %s; use %s".formatted(unknown, where,
                    YamlBinding.either(allowed)));
        }
        return keys;
    }

    private static String relaxed(String key) {
        return key.replace("-", "").replace("_", "").toLowerCase(Locale.ROOT);
    }

    private static List<String> names(AgentId id, String where, Object raw) {
        if (raw == null) {
            return List.of();
        }
        List<?> items = raw instanceof List<?> list ? list : List.of(raw);
        List<String> names = new ArrayList<>();
        for (Object item : items) {
            String name = item == null ? "" : item.toString().strip();
            if (name.isEmpty() || item instanceof Map<?, ?> || item instanceof List<?>) {
                throw refused(id, "has '" + item + "' in " + where + "; use a name");
            }
            names.add(name);
        }
        return names;
    }

    private static Duration duration(AgentId id, Object raw) {
        if (raw == null) {
            return HumanRules.DEFAULT_EXPIRES;
        }
        try {
            Duration expires = DurationStyle.detectAndParse(raw.toString().strip());
            if (!expires.isNegative() && !expires.isZero()) {
                return expires;
            }
        }
        catch (IllegalArgumentException ex) {
            // refused below
        }
        throw refused(id, "has '" + raw + "' in human.expires; use a positive duration such as 72h or 30m");
    }

    private static int whole(AgentId id, String where, Object raw, int fallback, int least) {
        if (raw == null && least <= fallback) {
            return fallback;
        }
        if (raw instanceof Integer number && number >= least) {
            return number;
        }
        throw refused(id, "has '" + raw + "' in " + where + "; use a whole number of at least " + least);
    }

    private static String string(Object raw) {
        return raw == null || raw.toString().isBlank() ? null : raw.toString().strip();
    }

    private static IllegalStateException refused(AgentId id, String problem) {
        return new IllegalStateException("Agent pack '" + id + "' " + problem);
    }

    private static IllegalStateException refused(AgentId id, String problem, Exception cause) {
        return new IllegalStateException("Agent pack '" + id + "' " + problem, cause);
    }
}
