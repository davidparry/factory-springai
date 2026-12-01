package com.davidparry.factory.bench;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.JsonNodeFactory;
import tools.jackson.databind.node.ObjectNode;
import tools.jackson.databind.node.StringNode;

/**
 * The reply a scripted model gives when a case says what the output must be and not the reply that
 * makes it: a base reply with every expectation written into it. Offline, that proves the case's
 * wiring and checks agree; live, the model has to earn it.
 */
public final class ExpectedReply {

    private static final JsonMapper JSON = JsonMapper.builder().build();

    private ExpectedReply() {
    }

    /** {@code base}, or an empty object, with each pointer set to a value its matcher accepts. */
    public static JsonNode overlay(JsonNode base, Map<String, AgentCase.Matcher> expectations) {
        JsonNode reply = base == null || !base.isObject() ? JsonNodeFactory.instance.objectNode() : base.deepCopy();
        for (Map.Entry<String, AgentCase.Matcher> expectation : expectations.entrySet()) {
            apply((ObjectNode) reply, expectation.getKey(), expectation.getValue());
        }
        return reply;
    }

    /** The last reply turn of a workflow agent's script as JSON, or {@code null} when it has none. */
    public static JsonNode finalReply(JsonNode script) {
        JsonNode last = null;
        if (script != null && script.isArray()) {
            for (JsonNode turn : script) {
                if (turn.has("reply") && !turn.has("agent")) {
                    last = turn.get("reply");
                }
            }
        }
        return last == null ? null : parsed(last);
    }

    /** A reply as the JSON it holds: an object as it stands, text read as JSON when it is. */
    public static JsonNode parsed(JsonNode reply) {
        if (reply.isString()) {
            String text = reply.asString();
            int start = text.indexOf('{');
            int end = text.lastIndexOf('}');
            if (start >= 0 && end > start) {
                try {
                    return JSON.readTree(text.substring(start, end + 1));
                }
                catch (RuntimeException ex) {
                    return reply;
                }
            }
        }
        return reply;
    }

    private static void apply(ObjectNode reply, String pointer, AgentCase.Matcher matcher) {
        List<String> steps = new ArrayList<>(List.of(pointer.substring(1).split("/", -1)));
        String last = steps.removeLast().replace("~1", "/").replace("~0", "~");
        JsonNode parent = reply;
        for (String raw : steps) {
            String step = raw.replace("~1", "/").replace("~0", "~");
            JsonNode next = child(parent, step);
            if (next == null || next.isNull() || next.isMissingNode()) {
                next = JsonNodeFactory.instance.objectNode();
                put(parent, step, next);
            }
            parent = next;
        }
        if (Boolean.TRUE.equals(matcher.absent())) {
            if (parent instanceof ObjectNode object) {
                object.remove(last);
            }
            return;
        }
        JsonNode value = child(parent, last);
        if (matcher.is() != null) {
            value = matcher.is().deepCopy();
        }
        else if (!matcher.oneOf().isEmpty()) {
            value = matcher.oneOf().getFirst().deepCopy();
        }
        if (!matcher.contains().isEmpty() || !matcher.excludes().isEmpty() || matcher.minSize() != null
                || matcher.size() != null || matcher.maxSize() != null) {
            ArrayNode array = value instanceof ArrayNode found ? found : JsonNodeFactory.instance.arrayNode();
            for (JsonNode wanted : matcher.contains()) {
                if (!contains(array, wanted)) {
                    array.add(wanted.deepCopy());
                }
            }
            for (JsonNode unwanted : matcher.excludes()) {
                for (int i = array.size() - 1; i >= 0; i--) {
                    if (array.get(i).equals(unwanted)) {
                        array.remove(i);
                    }
                }
            }
            int floor = Math.max(matcher.minSize() == null ? 0 : matcher.minSize(),
                    matcher.size() == null ? 0 : matcher.size());
            while (array.size() < floor) {
                array.add(array.isEmpty() ? StringNode.valueOf("a value the requirements leave open")
                        : array.get(array.size() - 1).deepCopy());
            }
            Integer ceiling = matcher.size() != null ? matcher.size() : matcher.maxSize();
            while (ceiling != null && array.size() > ceiling) {
                array.remove(array.size() - 1);
            }
            value = array;
        }
        if (!matcher.mentions().isEmpty()) {
            String words = String.join(", ", matcher.mentions());
            if (value instanceof ArrayNode array) {
                array.add(words);
            }
            else {
                String text = value == null || value.isNull() || value.isMissingNode() ? "" : value.asString();
                value = StringNode.valueOf(text.isBlank() ? words : text + " " + words);
            }
        }
        if (value != null) {
            put(parent, last, value);
        }
    }

    private static boolean contains(ArrayNode array, JsonNode wanted) {
        for (JsonNode item : array) {
            if (item.equals(wanted)) {
                return true;
            }
        }
        return false;
    }

    private static JsonNode child(JsonNode parent, String step) {
        if (parent instanceof ArrayNode array) {
            int index = Integer.parseInt(step);
            return index < array.size() ? array.get(index) : null;
        }
        return parent.get(step);
    }

    private static void put(JsonNode parent, String step, JsonNode value) {
        if (parent instanceof ArrayNode array) {
            int index = Integer.parseInt(step);
            while (array.size() <= index) {
                array.addNull();
            }
            array.set(index, value);
        }
        else if (parent instanceof ObjectNode object) {
            object.set(step, value);
        }
    }
}
