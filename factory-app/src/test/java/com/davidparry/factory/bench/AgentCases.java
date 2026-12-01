package com.davidparry.factory.bench;

import java.lang.reflect.ParameterizedType;
import java.lang.reflect.RecordComponent;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.MissingNode;

import com.davidparry.factory.domain.longterm.KnowledgeType;

/**
 * Reads case files. A case file is strict JSON: a key nothing reads fails the load, as a misspelt
 * key in {@code bench.yml} does, and so does a value of the wrong kind. An expectation whose value
 * is an object is a {@link AgentCase.Matcher}; any other value is what the pointer must equal.
 */
public final class AgentCases {

    static final Set<String> CASE_KEYS = Set.of("id", "label", "targets", "live", "input", "board", "longTerm", "mcp",
            "expect", "script");

    static final Set<String> BOARD_KEYS = Set.of("slice", "producer", "type", "value", "attempt");

    static final Set<String> LONG_TERM_KEYS = Set.of("type", "subject", "text", "confidence", "importance", "pinned");

    static final Set<String> EXPECT_KEYS = Set.of("output", "failure", "tools", "noTools", "mcpCalled", "noMcp",
            "promptContains", "checks");

    static final Set<String> MATCHER_KEYS = Set.of("is", "contains", "excludes", "mentions", "notMentions", "size",
            "minSize", "maxSize", "absent", "oneOf");

    static final Set<String> TURN_KEYS = Set.of("agent", "reply", "tool", "arguments");

    /** The output roots an improvement case may point at besides the decision's own fields. */
    static final Set<String> REPLY_ROOTS = Set.of("reply", "replies");

    private static final Pattern LABEL = Pattern.compile("[a-z0-9]+(-[a-z0-9]+)*");

    private static final JsonMapper JSON = JsonMapper.builder().build();

    private AgentCases() {
    }

    /** The case in {@code text}, read from {@code source}; a malformed file fails with what to fix. */
    public static AgentCase read(String source, String text) {
        JsonNode root;
        try {
            root = JSON.readTree(text);
        }
        catch (JacksonException ex) {
            throw new IllegalStateException(source + " is not JSON: " + ex.getOriginalMessage());
        }
        if (root == null || !root.isObject()) {
            throw new IllegalStateException(source + " must hold one JSON object");
        }
        Fields at = new Fields(source, "the case", root, CASE_KEYS);
        String id = at.text("id", true);
        String label = at.text("label", true);
        if (!LABEL.matcher(label).matches()) {
            throw new IllegalStateException(source + " has label '" + label
                    + "'; use lower-case words joined by hyphens, such as missing-value");
        }
        JsonNode input = at.node("input", true);
        return new AgentCase(id, label, at.texts("targets"), at.flag("live", true), input, board(at), longTerm(at),
                mcp(at), expect(new Fields(source, "expect", at.node("expect", true), EXPECT_KEYS)),
                root.path("script"), source, null);
    }

    private static List<AgentCase.BoardSeed> board(Fields at) {
        List<AgentCase.BoardSeed> seeds = new ArrayList<>();
        int index = 0;
        for (JsonNode item : at.array("board")) {
            Fields seed = new Fields(at.source, "board[" + index++ + "]", item, BOARD_KEYS);
            seeds.add(new AgentCase.BoardSeed(seed.text("slice", false), seed.text("producer", false),
                    seed.text("type", false), seed.node("value", true), seed.text("attempt", false)));
        }
        return seeds;
    }

    private static List<AgentCase.LongTermSeed> longTerm(Fields at) {
        List<AgentCase.LongTermSeed> seeds = new ArrayList<>();
        int index = 0;
        for (JsonNode item : at.array("longTerm")) {
            Fields seed = new Fields(at.source, "longTerm[" + index++ + "]", item, LONG_TERM_KEYS);
            String type = seed.text("type", true);
            KnowledgeType knowledge;
            try {
                knowledge = KnowledgeType.valueOf(type.toUpperCase(Locale.ROOT));
            }
            catch (IllegalArgumentException ex) {
                throw seed.refused("type", "'" + type + "'", "one of " + Arrays.toString(KnowledgeType.values()));
            }
            String text = seed.text("text", true);
            String subject = seed.text("subject", false);
            seeds.add(new AgentCase.LongTermSeed(knowledge, subject == null ? text : subject, text,
                    seed.number("confidence", 1.0), seed.number("importance", 0.8), seed.flag("pinned", false)));
        }
        return seeds;
    }

    private static Map<String, Map<String, String>> mcp(Fields at) {
        Map<String, Map<String, String>> fixture = new LinkedHashMap<>();
        JsonNode node = at.node("mcp", false);
        if (node.isMissingNode() || node.isNull()) {
            return fixture;
        }
        if (!node.isObject()) {
            throw at.refused("mcp", "a " + node.getNodeType(), "an object of tool to argument to answer");
        }
        for (Map.Entry<String, JsonNode> tool : node.properties()) {
            if (!tool.getValue().isObject()) {
                throw at.refused("mcp." + tool.getKey(), "a " + tool.getValue().getNodeType(),
                        "an object of argument to answer");
            }
            Map<String, String> answers = new LinkedHashMap<>();
            for (Map.Entry<String, JsonNode> answer : tool.getValue().properties()) {
                if (!answer.getValue().isString()) {
                    throw at.refused("mcp." + tool.getKey() + "." + answer.getKey(), "a "
                            + answer.getValue().getNodeType(), "the answer as text");
                }
                answers.put(answer.getKey(), answer.getValue().asString());
            }
            fixture.put(tool.getKey(), answers);
        }
        return fixture;
    }

    private static AgentCase.Expect expect(Fields at) {
        Map<String, AgentCase.Matcher> output = new LinkedHashMap<>();
        JsonNode node = at.node("output", false);
        if (!node.isMissingNode()) {
            if (!node.isObject()) {
                throw at.refused("output", "a " + node.getNodeType(), "an object of JSON pointer to expectation");
            }
            for (Map.Entry<String, JsonNode> expectation : node.properties()) {
                if (!expectation.getKey().startsWith("/")) {
                    throw at.refused("output", "'" + expectation.getKey() + "'", "a JSON pointer such as /status");
                }
                output.put(expectation.getKey(), matcher(at.source, "expect.output." + expectation.getKey(),
                        expectation.getValue()));
            }
        }
        return new AgentCase.Expect(output, at.text("failure", false), at.texts("tools"), at.texts("noTools"),
                at.texts("mcpCalled"), at.texts("noMcp"), at.texts("promptContains"), at.texts("checks"));
    }

    static AgentCase.Matcher matcher(String source, String where, JsonNode node) {
        if (!node.isObject()) {
            return AgentCase.Matcher.is(node);
        }
        Fields at = new Fields(source, where, node, MATCHER_KEYS);
        Integer size = at.node("size", false).isMissingNode() ? null : at.whole("size");
        Integer minSize = at.node("minSize", false).isMissingNode() ? null : at.whole("minSize");
        Integer maxSize = at.node("maxSize", false).isMissingNode() ? null : at.whole("maxSize");
        Boolean absent = at.node("absent", false).isMissingNode() ? null : at.flag("absent", false);
        JsonNode is = at.node("is", false);
        return new AgentCase.Matcher(is.isMissingNode() ? null : is, at.values("contains"), at.values("excludes"),
                at.texts("mentions"), at.texts("notMentions"), size, minSize, maxSize, absent, at.values("oneOf"));
    }

    /**
     * Why {@code pointer} names no field of {@code type}, or empty when it does: each step must be a
     * record component, an index into a list, or a key into a map.
     */
    public static Optional<String> pointerProblem(Class<?> type, String pointer, boolean replies) {
        if (!pointer.startsWith("/")) {
            return Optional.of("'" + pointer + "' is not a JSON pointer; start it with /");
        }
        String[] steps = pointer.substring(1).split("/", -1);
        if (replies && REPLY_ROOTS.contains(steps[0])) {
            return Optional.empty();
        }
        Type current = type;
        StringBuilder walked = new StringBuilder();
        for (String raw : steps) {
            String step = raw.replace("~1", "/").replace("~0", "~");
            Class<?> at = raw(current);
            if (Collection.class.isAssignableFrom(at)) {
                if (!step.chars().allMatch(Character::isDigit) || step.isEmpty()) {
                    return Optional.of(pointer + ": " + (walked.isEmpty() ? "the output" : walked) + " is a list; "
                            + "index it with a number, not '" + step + "'");
                }
                current = argument(current, 0);
            }
            else if (Map.class.isAssignableFrom(at)) {
                current = argument(current, 1);
            }
            else if (at.isRecord()) {
                RecordComponent found = null;
                for (RecordComponent component : at.getRecordComponents()) {
                    if (component.getName().equals(step)) {
                        found = component;
                    }
                }
                if (found == null) {
                    Set<String> names = new TreeSet<>();
                    for (RecordComponent component : at.getRecordComponents()) {
                        names.add(component.getName());
                    }
                    return Optional.of(pointer + ": " + at.getSimpleName() + " has no field '" + step + "'; it has "
                            + names);
                }
                current = found.getGenericType();
            }
            else {
                return Optional.of(pointer + ": " + (walked.isEmpty() ? "the output" : walked) + " is a "
                        + at.getSimpleName() + ", which has no field '" + step + "'");
            }
            walked.append('/').append(raw);
        }
        return Optional.empty();
    }

    private static Class<?> raw(Type type) {
        if (type instanceof Class<?> found) {
            return found;
        }
        if (type instanceof ParameterizedType parameterized && parameterized.getRawType() instanceof Class<?> found) {
            return found;
        }
        return Object.class;
    }

    private static Type argument(Type type, int index) {
        if (type instanceof ParameterizedType parameterized && parameterized.getActualTypeArguments().length > index) {
            return parameterized.getActualTypeArguments()[index];
        }
        return Object.class;
    }

    /** One JSON object's fields, refused with the file and the path when a key or a value is wrong. */
    private static final class Fields {

        private final String source;

        private final String where;

        private final JsonNode node;

        Fields(String source, String where, JsonNode node, Set<String> allowed) {
            this.source = source;
            this.where = where;
            this.node = node;
            if (node == null || !node.isObject()) {
                throw new IllegalStateException(source + " needs an object at " + where);
            }
            Set<String> unknown = new TreeSet<>();
            node.propertyNames().forEach(name -> {
                if (!allowed.contains(name)) {
                    unknown.add(name);
                }
            });
            if (!unknown.isEmpty()) {
                throw new IllegalStateException("%s has unknown keys %s in %s; use %s".formatted(source, unknown, where,
                        new TreeSet<>(allowed)));
            }
        }

        JsonNode node(String key, boolean required) {
            JsonNode value = this.node.get(key);
            if (value == null) {
                if (required) {
                    throw new IllegalStateException(this.source + " needs " + key + " in " + this.where);
                }
                return MissingNode.getInstance();
            }
            return value;
        }

        String text(String key, boolean required) {
            JsonNode value = node(key, required);
            if (value.isMissingNode() || value.isNull()) {
                if (required) {
                    throw new IllegalStateException(this.source + " needs " + key + " in " + this.where);
                }
                return null;
            }
            if (!value.isString() || value.asString().isBlank()) {
                throw refused(key, "a " + value.getNodeType(), "non-blank text");
            }
            return value.asString().strip();
        }

        List<String> texts(String key) {
            JsonNode value = node(key, false);
            if (value.isMissingNode() || value.isNull()) {
                return List.of();
            }
            if (value.isString()) {
                return List.of(value.asString());
            }
            if (!value.isArray()) {
                throw refused(key, "a " + value.getNodeType(), "text or an array of text");
            }
            List<String> texts = new ArrayList<>();
            for (JsonNode item : value) {
                if (!item.isString()) {
                    throw refused(key, "a " + item.getNodeType() + " item", "text");
                }
                texts.add(item.asString());
            }
            return texts;
        }

        List<JsonNode> values(String key) {
            JsonNode value = node(key, false);
            if (value.isMissingNode()) {
                return List.of();
            }
            if (!value.isArray()) {
                return List.of(value);
            }
            List<JsonNode> values = new ArrayList<>();
            value.forEach(values::add);
            return values;
        }

        List<JsonNode> array(String key) {
            JsonNode value = node(key, false);
            if (value.isMissingNode() || value.isNull()) {
                return List.of();
            }
            if (!value.isArray()) {
                throw refused(key, "a " + value.getNodeType(), "an array");
            }
            List<JsonNode> items = new ArrayList<>();
            value.forEach(items::add);
            return items;
        }

        boolean flag(String key, boolean otherwise) {
            JsonNode value = node(key, false);
            if (value.isMissingNode()) {
                return otherwise;
            }
            if (!value.isBoolean()) {
                throw refused(key, "a " + value.getNodeType(), "true or false");
            }
            return value.asBoolean();
        }

        double number(String key, double otherwise) {
            JsonNode value = node(key, false);
            if (value.isMissingNode()) {
                return otherwise;
            }
            if (!value.isNumber()) {
                throw refused(key, "a " + value.getNodeType(), "a number");
            }
            return value.asDouble();
        }

        int whole(String key) {
            JsonNode value = node(key, true);
            if (!value.isIntegralNumber() || value.asInt() < 0) {
                throw refused(key, "'" + value + "'", "a whole number");
            }
            return value.asInt();
        }

        IllegalStateException refused(String key, String found, String expected) {
            return new IllegalStateException(
                    "%s has %s at %s.%s; use %s".formatted(this.source, found, this.where, key, expected));
        }
    }
}
