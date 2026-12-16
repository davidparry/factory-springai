package com.davidparry.factory.specmcp.catalog;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * A spec document read from and written to JSON. Reading takes a missing optional field as empty and
 * ignores fields it does not know; a field of the wrong type, a missing required one or an unknown
 * status is refused with what was found. Writing puts the fields in the order the file has always had
 * them and leaves out every empty optional one, so a rewrite changes only what the edit changed.
 */
public final class SpecJson {

    private static final JsonMapper MAPPER = JsonMapper.builder().build();

    private SpecJson() {
    }

    /** The document {@code content} holds; a refusal names it {@code label}. */
    public static Spec read(String content, String label) {
        try {
            return spec(MAPPER.readTree(content));
        }
        catch (JacksonException ex) {
            throw new SpecException("spec: " + label + " is not readable JSON - " + ex.getOriginalMessage());
        }
        catch (Invalid ex) {
            throw new SpecException("spec: " + label + " is not readable JSON - " + ex.getMessage());
        }
    }

    /** {@code spec} as its file holds it: indented, and ending in a newline. */
    public static String render(Spec spec) {
        return JsonText.pretty(tree(spec)) + "\n";
    }

    /** {@code spec} as ordered JSON members. */
    public static Map<String, Object> tree(Spec spec) {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("project", spec.project);
        putIfPresent(out, "description", spec.description);
        putIfAny(out, "includes", spec.includes);
        out.put("requirements", spec.requirements.stream().map(SpecJson::tree).toList());
        return out;
    }

    /** {@code requirement} as ordered JSON members. */
    public static Map<String, Object> tree(Requirement requirement) {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("id", requirement.id);
        out.put("title", requirement.title);
        out.put("status", requirement.status);
        out.put("story", requirement.story);
        out.put("acceptanceCriteria", requirement.acceptanceCriteria);
        putIfPresent(out, "featureFile", requirement.featureFile);
        putIfAny(out, "productionFiles", requirement.productionFiles);
        putIfPresent(out, "type", requirement.type);
        putIfPresent(out, "request", requirement.request);
        putIfPresent(out, "parent", requirement.parent);
        putIfAny(out, "derived", requirement.derived);
        if (requirement.decomposition != null) {
            out.put("decomposition", tree(requirement.decomposition));
        }
        if (requirement.acceptance != null) {
            Map<String, Object> acceptance = new LinkedHashMap<>();
            acceptance.put("by", requirement.acceptance.by().wire());
            acceptance.put("wording", requirement.acceptance.wording());
            out.put("acceptance", acceptance);
        }
        putIfAny(out, "proposals", requirement.proposals.stream().map(SpecJson::tree).toList());
        putIfAny(out, "questions", requirement.questions.stream().map(SpecJson::tree).toList());
        return out;
    }

    /** {@code question} as ordered JSON members. */
    public static Map<String, Object> tree(Question question) {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("number", question.number);
        out.put("text", question.text);
        out.put("blocking", question.blocking);
        putIfPresent(out, "answer", question.answer);
        return out;
    }

    private static Map<String, Object> tree(Decomposition decomposition) {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("mode", decomposition.mode.wire());
        out.put("state", decomposition.state.wire());
        out.put("confirmed", decomposition.confirmed);
        out.put("fingerprint", decomposition.fingerprint);
        out.put("ready", decomposition.ready);
        return out;
    }

    private static Map<String, Object> tree(Proposal proposal) {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("number", proposal.number);
        out.put("title", proposal.title);
        out.put("story", proposal.story);
        out.put("acceptanceCriteria", proposal.acceptanceCriteria);
        out.put("fingerprint", proposal.fingerprint);
        out.put("status", proposal.status.wire());
        putIfPresent(out, "requirement", proposal.requirement);
        putIfPresent(out, "reason", proposal.reason);
        putIfAny(out, "findings", proposal.findings);
        return out;
    }

    private static void putIfPresent(Map<String, Object> out, String key, String value) {
        if (value != null) {
            out.put(key, value);
        }
    }

    private static void putIfAny(Map<String, Object> out, String key, List<?> values) {
        if (!values.isEmpty()) {
            out.put(key, values);
        }
    }

    // ---------------------------------------------------------------- reading

    private static Spec spec(JsonNode node) {
        Fields fields = new Fields(node, "struct Spec");
        Spec spec = new Spec();
        spec.project = fields.string("project", "");
        spec.description = fields.optionalString("description");
        spec.includes = fields.strings("includes");
        spec.requirements = fields.list("requirements", SpecJson::requirement);
        return spec;
    }

    private static Requirement requirement(JsonNode node) {
        Fields fields = new Fields(node, "struct Requirement");
        Requirement requirement = new Requirement();
        requirement.id = fields.requiredString("id");
        requirement.title = fields.string("title", "");
        requirement.status = fields.string("status", "");
        requirement.story = fields.string("story", "");
        requirement.acceptanceCriteria = fields.strings("acceptanceCriteria");
        requirement.featureFile = fields.optionalString("featureFile");
        requirement.productionFiles = fields.strings("productionFiles");
        requirement.type = fields.optionalString("type");
        requirement.request = fields.optionalString("request");
        requirement.parent = fields.optionalString("parent");
        requirement.derived = fields.strings("derived");
        requirement.decomposition = fields.optional("decomposition", SpecJson::decomposition);
        requirement.acceptance = fields.optional("acceptance", SpecJson::acceptance);
        requirement.proposals = fields.list("proposals", SpecJson::proposal);
        requirement.questions = fields.list("questions", SpecJson::question);
        return requirement;
    }

    private static Decomposition decomposition(JsonNode node) {
        Fields fields = new Fields(node, "struct Decomposition");
        Decomposition decomposition = new Decomposition();
        decomposition.mode = fields.required("mode", value -> variant(value, Decomposition.Mode.values()));
        decomposition.state = fields.required("state", value -> variant(value, Decomposition.State.values()));
        decomposition.confirmed = fields.bool("confirmed");
        decomposition.fingerprint = fields.requiredString("fingerprint");
        decomposition.ready = fields.bool("ready");
        return decomposition;
    }

    private static Acceptance acceptance(JsonNode node) {
        Fields fields = new Fields(node, "struct Acceptance");
        return new Acceptance(fields.required("by", value -> variant(value, Acceptance.By.values())),
                fields.requiredString("wording"));
    }

    private static Proposal proposal(JsonNode node) {
        Fields fields = new Fields(node, "struct Proposal");
        Proposal proposal = new Proposal();
        proposal.number = fields.required("number", SpecJson::number);
        proposal.title = fields.string("title", "");
        proposal.story = fields.string("story", "");
        proposal.acceptanceCriteria = fields.strings("acceptanceCriteria");
        proposal.fingerprint = fields.requiredString("fingerprint");
        proposal.status = fields.required("status", value -> variant(value, Proposal.Status.values()));
        proposal.requirement = fields.optionalString("requirement");
        proposal.reason = fields.optionalString("reason");
        proposal.findings = fields.strings("findings");
        return proposal;
    }

    private static Question question(JsonNode node) {
        Fields fields = new Fields(node, "struct Question");
        Question question = new Question();
        question.number = fields.required("number", SpecJson::number);
        question.text = fields.requiredString("text");
        question.blocking = fields.bool("blocking");
        question.answer = fields.optionalString("answer");
        return question;
    }

    private static String string(JsonNode node) {
        if (!node.isString()) {
            throw new Invalid("invalid type: " + found(node) + ", expected a string");
        }
        return node.stringValue();
    }

    private static long number(JsonNode node) {
        if (!node.isIntegralNumber()) {
            throw new Invalid("invalid type: " + found(node) + ", expected u32");
        }
        if (!node.canConvertToLong() || node.longValue() < 0 || node.longValue() > 0xFFFF_FFFFL) {
            throw new Invalid("invalid value: integer `" + node.bigIntegerValue() + "`, expected u32");
        }
        return node.longValue();
    }

    private static <E extends Enum<E> & Wire> E variant(JsonNode node, E[] values) {
        String text = string(node);
        for (E value : values) {
            if (value.wire().equals(text)) {
                return value;
            }
        }
        List<String> names = new ArrayList<>();
        for (E value : values) {
            names.add("`" + value.wire() + "`");
        }
        String expected = names.size() == 2 ? names.get(0) + " or " + names.get(1)
                : "one of " + String.join(", ", names);
        throw new Invalid("unknown variant `" + text + "`, expected " + expected);
    }

    private static String found(JsonNode node) {
        if (node.isNull()) {
            return "null";
        }
        if (node.isBoolean()) {
            return "boolean `" + node.booleanValue() + "`";
        }
        if (node.isString()) {
            return "string " + Words.debug(node.stringValue());
        }
        if (node.isIntegralNumber()) {
            return "integer `" + node.bigIntegerValue() + "`";
        }
        if (node.isNumber()) {
            return "floating point `" + node.numberValue() + "`";
        }
        return node.isArray() ? "sequence" : "map";
    }

    /** The members of one JSON object, read field by field. */
    private static final class Fields {

        private final JsonNode node;

        Fields(JsonNode node, String expected) {
            if (!node.isObject()) {
                throw new Invalid("invalid type: " + found(node) + ", expected " + expected);
            }
            this.node = node;
        }

        String string(String name, String absent) {
            JsonNode value = this.node.get(name);
            return value == null ? absent : SpecJson.string(value);
        }

        String requiredString(String name) {
            return required(name, SpecJson::string);
        }

        String optionalString(String name) {
            return optional(name, SpecJson::string);
        }

        boolean bool(String name) {
            JsonNode value = this.node.get(name);
            if (value == null) {
                return false;
            }
            if (!value.isBoolean()) {
                throw new Invalid("invalid type: " + found(value) + ", expected a boolean");
            }
            return value.booleanValue();
        }

        List<String> strings(String name) {
            return list(name, SpecJson::string);
        }

        <T> List<T> list(String name, Function<JsonNode, T> element) {
            JsonNode value = this.node.get(name);
            List<T> out = new ArrayList<>();
            if (value == null) {
                return out;
            }
            if (!value.isArray()) {
                throw new Invalid("invalid type: " + found(value) + ", expected a sequence");
            }
            for (JsonNode item : value) {
                out.add(element.apply(item));
            }
            return out;
        }

        <T> T optional(String name, Function<JsonNode, T> read) {
            JsonNode value = this.node.get(name);
            return value == null || value.isNull() ? null : read.apply(value);
        }

        <T> T required(String name, Function<JsonNode, T> read) {
            JsonNode value = this.node.get(name);
            if (value == null) {
                throw new Invalid("missing field `" + name + "`");
            }
            return read.apply(value);
        }
    }

    /** A document that is JSON but not a spec document. */
    private static final class Invalid extends RuntimeException {

        Invalid(String message) {
            super(message);
        }
    }
}
