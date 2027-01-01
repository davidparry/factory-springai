package com.davidparry.factory.bench;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.JsonNodeFactory;

import com.davidparry.factory.adapter.agent.FactoryMcpMetaConverter;
import com.davidparry.factory.domain.agent.Skill;
import com.davidparry.factory.domain.agent.StepFailure;

/**
 * The checks one run of a case must pass. Hard checks hold for every case on every model: the run
 * ended as the case says, every reply parsed, the guard agreed with the case, each MCP call carried
 * the running agent and nothing more, the prompt held the pack's skills and the case's text, and
 * offline the script was used up. Label checks are the case's own expectations; offline they must
 * all pass, and a live suite gates them by label at the floors in {@code bench.yml}.
 */
public final class CaseChecks {

    private static final Set<String> META_KEYS = Set.of(FactoryMcpMetaConverter.AGENT, FactoryMcpMetaConverter.CALL);

    private CaseChecks() {
    }

    /** Whether a check gates every case or is weighed by label. */
    public enum Kind {
        HARD, LABEL
    }

    /** One check's outcome and, when it failed, why. */
    public record Check(String name, Kind kind, boolean passed, String detail) {
    }

    /** Every check one run went through. */
    public record Result(CaseRun run, List<Check> checks) {

        public Result {
            checks = List.copyOf(checks);
        }

        public boolean passed() {
            return this.checks.stream().allMatch(Check::passed);
        }

        public boolean hardPassed() {
            return this.checks.stream().filter(check -> check.kind() == Kind.HARD).allMatch(Check::passed);
        }

        public List<Check> failed() {
            return this.checks.stream().filter(check -> !check.passed()).toList();
        }

        /** The failed checks, one per line, for an assertion message. */
        public String describe() {
            StringBuilder out = new StringBuilder();
            for (Check check : failed()) {
                out.append(check.kind()).append(' ').append(check.name()).append(": ").append(check.detail())
                        .append('\n');
            }
            return out.toString();
        }
    }

    /** What the parse check holds against: a reply that would not parse, or a guard that refused the output. */
    enum Category {
        NONE, PARSE, GUARD, MCP, OTHER
    }

    /**
     * Checks {@code run} of a case of {@code entry}.
     *
     * @param leftovers the scripted turns the run left unused; {@code null} when the models are not scripted
     */
    public static Result check(BenchEntry entry, CaseRun run, List<String> leftovers) {
        List<Check> checks = new ArrayList<>();
        AgentCase.Expect expect = run.source().expect();
        boolean improvement = entry.runner() == BenchEntry.Runner.IMPROVEMENT;
        boolean computed = entry.computed();
        Category category = category(run.failure());
        boolean expected = expect.failure() != null && expect.failure().equals(run.reason());

        if (run.error() != null) {
            checks.add(hard("run", false, run.error()));
        }
        else if (category == Category.OTHER && !expected) {
            checks.add(hard("run", false, "the step failed: " + describe(run.failure())));
        }
        else if (run.ownCalls().isEmpty() && !expected && !computed) {
            checks.add(hard("run", false, entry.id() + " was never asked"));
        }
        else {
            checks.add(hard("run", true, ""));
        }

        if (improvement) {
            List<String> unreadable = run.ownCalls().stream().map(CaseRun.ModelCall::reply)
                    .filter(reply -> !ExpectedReply.parsed(JsonNodeFactory.instance.stringNode(reply)).isObject())
                    .toList();
            checks.add(hard("parse", unreadable.isEmpty(), unreadable.isEmpty() ? ""
                    : unreadable.size() + " replies held no JSON object, the first: " + clip(unreadable.getFirst())));
        }
        else {
            checks.add(hard("parse", category != Category.PARSE || expected,
                    category == Category.PARSE ? describe(run.failure()) : run.repairs() + " repairs"));
            if (expect.failure() != null) {
                checks.add(hard("guard", expected, expected ? "" : "expected the step to fail with "
                        + expect.failure() + ", and it " + (run.failure() == null ? "returned an output"
                                : "failed with " + describe(run.failure()))));
            }
            else {
                checks.add(hard("guard", category != Category.GUARD,
                        category == Category.GUARD ? "the guard refused the output: " + describe(run.failure()) : ""));
            }
            List<String> meta = metaProblems(entry, run);
            checks.add(hard("mcp-meta", category != Category.MCP && meta.isEmpty(),
                    category == Category.MCP ? describe(run.failure()) : String.join("; ", meta)));
        }

        List<String> prompt = new ArrayList<>();
        for (Skill skill : entry.pack().skills()) {
            if (!run.systemPrompt().contains("## Skill: " + skill.title())) {
                prompt.add("the system prompt has no skill '" + skill.title() + "'");
            }
        }
        if (!improvement && run.systemPrompt().isEmpty() && !run.ownCalls().isEmpty()) {
            prompt.add("no pack row was recorded for " + entry.id());
        }
        for (String text : expect.promptContains()) {
            if (!run.firstPrompt().contains(text)) {
                prompt.add("the first prompt does not hold '" + text + "'");
            }
        }
        checks.add(hard("prompt", prompt.isEmpty(), String.join("; ", prompt)));

        if (leftovers != null && !computed) {
            checks.add(hard("script", leftovers.isEmpty(), leftovers.isEmpty() ? ""
                    : "the run left " + leftovers.size() + " scripted turns unused: " + leftovers));
        }

        labels(entry, run, expect, checks);
        return new Result(run, checks);
    }

    private static void labels(BenchEntry entry, CaseRun run, AgentCase.Expect expect, List<Check> checks) {
        if (!expect.output().isEmpty()) {
            List<String> wrong = new ArrayList<>();
            if (run.output().isMissingNode()) {
                wrong.add("the run returned no output");
            }
            else {
                expect.output().forEach((pointer, matcher) -> mismatch(run.output(), pointer, matcher)
                        .ifPresent(problem -> wrong.add(pointer + " " + problem)));
            }
            checks.add(label("output", wrong.isEmpty(), String.join("; ", wrong)));
        }
        if (!expect.tools().isEmpty() || !expect.noTools().isEmpty()) {
            List<String> called = run.tools().stream().filter(tool -> entry.id().value().equals(tool.agent()))
                    .map(CaseRun.ToolCall::name).toList();
            List<String> wrong = new ArrayList<>();
            expect.tools().stream().filter(tool -> !called.contains(tool)).forEach(tool -> wrong.add(tool + " was not called"));
            expect.noTools().stream().filter(called::contains).forEach(tool -> wrong.add(tool + " was called"));
            checks.add(label("tools", wrong.isEmpty(), String.join("; ", wrong) + (wrong.isEmpty() ? ""
                    : "; the calls were " + called)));
        }
        if (!expect.mcpCalled().isEmpty() || !expect.noMcp().isEmpty()) {
            List<String> called = run.mcpCalls().stream().map(SyntheticMcpServer.Call::tool).toList();
            List<String> wrong = new ArrayList<>();
            expect.mcpCalled().stream().filter(tool -> !called.contains(tool))
                    .forEach(tool -> wrong.add(tool + " was not called"));
            expect.noMcp().stream().filter(called::contains).forEach(tool -> wrong.add(tool + " was called"));
            checks.add(label("mcp", wrong.isEmpty(), String.join("; ", wrong)));
        }
        String requirements = requirements(entry, run.source());
        for (String name : expect.checks()) {
            BenchCheck check = BenchCheck.named(name).orElseThrow();
            Optional<String> failure = run.output().isMissingNode() ? Optional.of("the run returned no output")
                    : check.failure(new BenchCheck.Subject(run.source().input(), run.output(), requirements));
            checks.add(label("check:" + name, failure.isEmpty(), failure.orElse("")));
        }
    }

    /** The requirements text a case's input holds, where the manifest seeds it from or the input's own text. */
    static String requirements(BenchEntry entry, AgentCase run) {
        BenchManifest.Seed seed = entry.manifest().seed();
        if (seed != null && seed.requirements() != null) {
            return run.input().at(seed.requirements()).asString("");
        }
        return run.input().path("text").asString(run.input().path("requirements").asString(""));
    }

    static Category category(StepFailure failure) {
        if (failure == null) {
            return Category.NONE;
        }
        String detail = failure.detail() == null ? "" : failure.detail();
        return switch (failure.reason()) {
            case "unparseable", "empty-output", "output-truncated", "unexpected-finish" -> Category.PARSE;
            case "schema-invalid" -> detail.startsWith("after ") && detail.contains("repairs") ? Category.PARSE
                    : Category.GUARD;
            case "traceability" -> Category.GUARD;
            case "mcp-unverified" -> Category.MCP;
            default -> Category.OTHER;
        };
    }

    private static List<String> metaProblems(BenchEntry entry, CaseRun run) {
        List<String> problems = new ArrayList<>();
        for (SyntheticMcpServer.Call call : run.mcpCalls()) {
            Map<String, Object> meta = call.meta();
            if (!meta.keySet().equals(META_KEYS)) {
                problems.add(call.tool() + " carried _meta keys " + meta.keySet() + ", not exactly " + META_KEYS);
            }
            Object agent = meta.get(FactoryMcpMetaConverter.AGENT);
            if (agent != null && !entry.id().value().equals(agent) && !run.calls().stream()
                    .anyMatch(model -> model.agent().equals(agent))) {
                problems.add(call.tool() + " carried agent " + agent + ", which was not running");
            }
            Object id = meta.get(FactoryMcpMetaConverter.CALL);
            if (!(id instanceof String text) || text.isBlank()) {
                problems.add(call.tool() + " carried no call id");
            }
        }
        return problems;
    }

    /** Why the value at {@code pointer} fails {@code matcher}, or empty when it passes. */
    static Optional<String> mismatch(JsonNode output, String pointer, AgentCase.Matcher matcher) {
        JsonNode value = output.at(pointer);
        boolean missing = value.isMissingNode() || value.isNull();
        if (Boolean.TRUE.equals(matcher.absent())) {
            return missing ? Optional.empty() : Optional.of("is " + clip(value.toString()) + ", not absent");
        }
        if (missing && (matcher.is() == null || !matcher.is().isNull())) {
            return Optional.of("is absent");
        }
        if (matcher.is() != null && !same(matcher.is(), value)) {
            return Optional.of("is " + clip(value.toString()) + ", not " + matcher.is());
        }
        if (!matcher.oneOf().isEmpty() && matcher.oneOf().stream().noneMatch(option -> same(option, value))) {
            return Optional.of("is " + clip(value.toString()) + ", not one of " + matcher.oneOf());
        }
        for (JsonNode wanted : matcher.contains()) {
            if (!holds(value, wanted)) {
                return Optional.of("leaves out " + wanted + " (it is " + clip(value.toString()) + ")");
            }
        }
        for (JsonNode unwanted : matcher.excludes()) {
            if (holds(value, unwanted)) {
                return Optional.of("holds " + unwanted + " (it is " + clip(value.toString()) + ")");
            }
        }
        String text = (value.isString() ? value.asString() : value.toString()).toLowerCase(Locale.ROOT);
        for (String mention : matcher.mentions()) {
            if (!text.contains(mention.toLowerCase(Locale.ROOT))) {
                return Optional.of("does not mention '" + mention + "' (it is " + clip(value.toString()) + ")");
            }
        }
        for (String mention : matcher.notMentions()) {
            if (text.contains(mention.toLowerCase(Locale.ROOT))) {
                return Optional.of("mentions '" + mention + "' (it is " + clip(value.toString()) + ")");
            }
        }
        if (matcher.size() != null && (!value.isArray() || value.size() != matcher.size())) {
            return Optional.of("has " + (value.isArray() ? value.size() + " items" : "no items") + ", not "
                    + matcher.size());
        }
        if (matcher.minSize() != null && (!value.isArray() || value.size() < matcher.minSize())) {
            return Optional.of("has " + (value.isArray() ? value.size() + " items" : "no items") + ", fewer than "
                    + matcher.minSize());
        }
        if (matcher.maxSize() != null && (!value.isArray() || value.size() > matcher.maxSize())) {
            return Optional.of("has " + (value.isArray() ? value.size() + " items" : "no items") + ", more than "
                    + matcher.maxSize());
        }
        return Optional.empty();
    }

    /** Equal JSON, numbers by value, and text against a number or a boolean by its text. */
    static boolean same(JsonNode expected, JsonNode actual) {
        if (expected.equals(actual)) {
            return true;
        }
        if (expected.isNumber() && actual.isNumber()) {
            return new BigDecimal(expected.asString()).compareTo(new BigDecimal(actual.asString())) == 0;
        }
        if (expected.isString() && (actual.isNumber() || actual.isBoolean())) {
            return expected.asString().equals(actual.asString());
        }
        return false;
    }

    /** An array holding the value, or a text item naming it as a whole word; text holding it as a word. */
    private static boolean holds(JsonNode value, JsonNode wanted) {
        if (value.isArray()) {
            for (JsonNode item : value) {
                if (same(wanted, item) || wanted.isString() && item.isString() && word(item.asString(), wanted.asString())) {
                    return true;
                }
            }
            return false;
        }
        return value.isString() && wanted.isString() && word(value.asString(), wanted.asString());
    }

    private static boolean word(String text, String word) {
        return Pattern.compile("(?<![\\w-])" + Pattern.quote(word) + "(?![\\w-])").matcher(text).find();
    }

    private static String describe(StepFailure failure) {
        return failure == null ? "no failure" : failure.reason() + " (" + failure.detail() + ")";
    }

    static String clip(String text) {
        return text.length() <= 160 ? text : text.substring(0, 157) + "...";
    }

    private static Check hard(String name, boolean passed, String detail) {
        return new Check(name, Kind.HARD, passed, passed ? "" : detail);
    }

    private static Check label(String name, boolean passed, String detail) {
        return new Check(name, Kind.LABEL, passed, passed ? "" : detail);
    }
}
