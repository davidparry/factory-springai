package com.davidparry.factory.adapter.obsidian;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.dataformat.yaml.YAMLMapper;
import tools.jackson.dataformat.yaml.YAMLWriteFeature;

import com.davidparry.factory.domain.longterm.KnowledgeType;
import com.davidparry.factory.domain.longterm.Proposition;
import com.davidparry.factory.domain.longterm.PropositionStatus;
import com.davidparry.factory.domain.longterm.SourceRef;
import com.davidparry.factory.domain.memory.ContextId;
import com.davidparry.factory.domain.memory.WorkId;

/**
 * A proposition as an Obsidian note: YAML properties between two {@code ---} lines, which Obsidian
 * shows as the note's properties, then the statement as the note's body, exactly as it was stated.
 *
 * <p>Every property the factory reads carries a {@code factory-} prefix, so none collides with a
 * property type the vault already defines, such as {@code created} or {@code status}. Strings are
 * quoted, so YAML never reads one as a number, a boolean or null. {@code aliases} and {@code tags}
 * are written for Obsidian's quick switcher and tag pane and never read back. The last access time
 * is not in the note: the repository keeps it beside the notes, so reading a note never rewrites
 * it.
 *
 * <p>Reading is lenient, because Obsidian's property editor may rewrite what it touches: a number
 * or a boolean may come back quoted, a date and time without its zone, which is read as UTC, and a
 * one-item list as a plain string. A note that still does not make a proposition is refused with a
 * reason such as {@code factory-confidence is not a number}, which may quote a number from the note
 * but never its body or a text property.
 */
final class ObsidianNotes {

    static final String FENCE = "---";

    static final String ID = "factory-id";

    static final String CONTEXT = "factory-context";

    static final String SUBJECT = "factory-subject";

    static final String TYPE = "factory-type";

    static final String STATUS = "factory-status";

    static final String CONFIDENCE = "factory-confidence";

    static final String IMPORTANCE = "factory-importance";

    static final String DECAY = "factory-decay";

    static final String LEVEL = "factory-level";

    static final String PINNED = "factory-pinned";

    static final String REINFORCED = "factory-reinforced";

    static final String PRODUCER = "factory-producer";

    static final String CREATED = "factory-created";

    static final String REVISED = "factory-revised";

    static final String SOURCES = "factory-sources";

    private static final YAMLMapper YAML = YAMLMapper.builder().disable(YAMLWriteFeature.SPLIT_LINES).build();

    private ObsidianNotes() {
    }

    /** The note for {@code proposition}; its body is the text followed by one line break. */
    static String write(Proposition proposition) {
        Map<String, Object> properties = new LinkedHashMap<>();
        properties.put(ID, proposition.id().toString());
        properties.put(CONTEXT, proposition.context().value());
        properties.put(SUBJECT, proposition.subject());
        properties.put(TYPE, lower(proposition.type()));
        properties.put(STATUS, lower(proposition.status()));
        properties.put(CONFIDENCE, proposition.confidence());
        properties.put(IMPORTANCE, proposition.importance());
        properties.put(DECAY, proposition.decay());
        properties.put(LEVEL, proposition.level());
        properties.put(PINNED, proposition.pinned());
        properties.put(REINFORCED, proposition.reinforceCount());
        properties.put(PRODUCER, proposition.producer());
        properties.put(CREATED, proposition.created().toString());
        properties.put(REVISED, proposition.revised().toString());
        properties.put(SOURCES, proposition.sources().stream().map(ObsidianNotes::source).toList());
        properties.put("aliases", List.of(proposition.subject()));
        properties.put("tags", List.of("factory/" + lower(proposition.type()), "factory/" + lower(proposition.status())));
        return YAML.writeValueAsString(properties) + FENCE + "\n" + proposition.text() + "\n";
    }

    /**
     * The proposition a note holds. Its last access is its revision time until the repository says
     * otherwise.
     *
     * @throws UnreadableNote when the note does not make a proposition
     */
    static Proposition read(String note) {
        String content = note.startsWith("\uFEFF") ? note.substring(1) : note;
        int firstBreak = content.indexOf('\n');
        if (firstBreak < 0 || !content.substring(0, firstBreak).stripTrailing().equals(FENCE)) {
            throw new UnreadableNote("it does not start with properties between --- lines");
        }
        int line = firstBreak + 1;
        while (true) {
            int end = content.indexOf('\n', line);
            if (end < 0) {
                throw new UnreadableNote("its properties have no closing --- line");
            }
            if (content.substring(line, end).stripTrailing().equals(FENCE)) {
                return proposition(properties(content.substring(firstBreak + 1, line)), body(content.substring(end + 1)));
            }
            line = end + 1;
        }
    }

    private static JsonNode properties(String yaml) {
        JsonNode properties;
        try {
            properties = YAML.readTree(yaml);
        }
        catch (JacksonException ex) {
            throw new UnreadableNote("its properties are not valid YAML");
        }
        if (properties == null || !properties.isObject()) {
            throw new UnreadableNote("its properties are not a set of names and values");
        }
        return properties;
    }

    private static String body(String body) {
        return body.endsWith("\n") ? body.substring(0, body.length() - 1) : body;
    }

    private static Proposition proposition(JsonNode properties, String text) {
        try {
            return new Proposition(id(properties), new ContextId(text(properties, CONTEXT)),
                    text(properties, SUBJECT), text, choice(KnowledgeType.class, properties, TYPE),
                    number(properties, CONFIDENCE), number(properties, IMPORTANCE), number(properties, DECAY),
                    Math.toIntExact(whole(properties, LEVEL)), choice(PropositionStatus.class, properties, STATUS),
                    flag(properties, PINNED), Math.toIntExact(whole(properties, REINFORCED)), sources(properties),
                    text(properties, PRODUCER), instant(properties, CREATED), instant(properties, REVISED), null);
        }
        catch (ArithmeticException ex) {
            throw new UnreadableNote("a count in its properties is too large");
        }
        catch (IllegalArgumentException ex) {
            throw new UnreadableNote(ex.getMessage());
        }
    }

    private static JsonNode scalar(JsonNode properties, String name) {
        JsonNode value = properties.get(name);
        if (value == null || value.isNull()) {
            throw new UnreadableNote(name + " is missing");
        }
        if (!value.isValueNode()) {
            throw new UnreadableNote(name + " is not a single value");
        }
        return value;
    }

    private static String text(JsonNode properties, String name) {
        return scalar(properties, name).asString();
    }

    private static UUID id(JsonNode properties) {
        try {
            return UUID.fromString(text(properties, ID));
        }
        catch (IllegalArgumentException ex) {
            throw new UnreadableNote(ID + " is not a GUID");
        }
    }

    private static long whole(JsonNode properties, String name) {
        JsonNode value = scalar(properties, name);
        if (value.isIntegralNumber()) {
            return value.longValue();
        }
        try {
            return Long.parseLong(value.asString().strip());
        }
        catch (NumberFormatException ex) {
            throw new UnreadableNote(name + " is not a whole number");
        }
    }

    private static double number(JsonNode properties, String name) {
        JsonNode value = scalar(properties, name);
        if (value.isNumber()) {
            return value.doubleValue();
        }
        try {
            return Double.parseDouble(value.asString().strip());
        }
        catch (NumberFormatException ex) {
            throw new UnreadableNote(name + " is not a number");
        }
    }

    private static boolean flag(JsonNode properties, String name) {
        JsonNode value = scalar(properties, name);
        if (value.isBoolean()) {
            return value.booleanValue();
        }
        return switch (value.asString().strip().toLowerCase(Locale.ROOT)) {
            case "true" -> true;
            case "false" -> false;
            default -> throw new UnreadableNote(name + " is neither true nor false");
        };
    }

    private static <E extends Enum<E>> E choice(Class<E> type, JsonNode properties, String name) {
        String value = text(properties, name).strip().toUpperCase(Locale.ROOT);
        for (E constant : type.getEnumConstants()) {
            if (constant.name().equals(value)) {
                return constant;
            }
        }
        throw new UnreadableNote(name + " is not one of " + Arrays.stream(type.getEnumConstants())
                .map(ObsidianNotes::lower).toList());
    }

    private static Instant instant(JsonNode properties, String name) {
        String value = text(properties, name).strip();
        try {
            return Instant.parse(value);
        }
        catch (DateTimeParseException notAnInstant) {
            try {
                return LocalDateTime.parse(value).toInstant(ZoneOffset.UTC);
            }
            catch (DateTimeParseException notADateTime) {
                try {
                    return LocalDate.parse(value).atStartOfDay().toInstant(ZoneOffset.UTC);
                }
                catch (DateTimeParseException notADate) {
                    throw new UnreadableNote(name + " is not a date and time");
                }
            }
        }
    }

    private static List<SourceRef> sources(JsonNode properties) {
        JsonNode value = properties.get(SOURCES);
        if (value == null || value.isNull()) {
            return List.of();
        }
        if (value.isValueNode()) {
            return List.of(source(value.asString()));
        }
        if (!value.isArray()) {
            throw new UnreadableNote(SOURCES + " is not a list");
        }
        List<SourceRef> sources = new ArrayList<>(value.size());
        for (int i = 0; i < value.size(); i++) {
            sources.add(source(value.get(i).asString()));
        }
        return sources;
    }

    private static String source(SourceRef source) {
        return source.work().value() + "#" + source.sequence();
    }

    /** {@code work#sequence}, split at the last {@code #} because a work id may hold any character. */
    private static SourceRef source(String value) {
        int hash = value.lastIndexOf('#');
        if (hash < 1) {
            throw new UnreadableNote(SOURCES + " holds an entry that is not work#sequence");
        }
        try {
            return new SourceRef(new WorkId(value.substring(0, hash)), Long.parseLong(value.substring(hash + 1).strip()));
        }
        catch (NumberFormatException ex) {
            throw new UnreadableNote(SOURCES + " holds an entry that is not work#sequence");
        }
    }

    private static String lower(Enum<?> constant) {
        return constant.name().toLowerCase(Locale.ROOT);
    }

    /**
     * A note that does not make a proposition; the message says why without quoting its body or a
     * text property.
     */
    static final class UnreadableNote extends RuntimeException {

        UnreadableNote(String reason) {
            super(reason);
        }
    }
}
