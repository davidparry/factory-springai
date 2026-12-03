package com.davidparry.factory.adapter.obsidian;

import java.time.Instant;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.dataformat.yaml.YAMLMapper;
import tools.jackson.dataformat.yaml.YAMLWriteFeature;

import com.embabel.dice.proposition.EntityMention;
import com.embabel.dice.proposition.Proposition;
import com.embabel.dice.proposition.PropositionStatus;

import com.davidparry.factory.adapter.longterm.PropositionCodec;

/**
 * A DICE proposition as an Obsidian note: YAML properties between two {@code ---} lines, which
 * Obsidian shows as the note's properties, then the statement as the note's body, exactly as it was
 * stated.
 *
 * <p>{@code factory-dice} holds the whole proposition as DICE writes it. The statement and the
 * properties a person may change in Obsidian, {@code factory-status}, {@code factory-confidence},
 * {@code factory-importance}, {@code factory-decay} and {@code factory-pinned}, are read over it, so an
 * edit made in Obsidian counts from the next read; one left out keeps what DICE wrote. The other
 * properties are there to be seen. Every property carries a {@code factory-} prefix, so none collides
 * with a property type the vault already defines, such as {@code created} or {@code status}. Strings
 * are quoted, so YAML never reads one as a number, a boolean or null. {@code aliases} and {@code tags}
 * are written for Obsidian's quick switcher and tag pane and never read back.
 *
 * <p>Reading is lenient, because Obsidian's property editor may rewrite what it touches: a number
 * or a boolean may come back quoted. A note that still does not make a proposition is refused with a
 * reason such as {@code factory-confidence is not a number}, which may quote a number from the note
 * but never its body or a text property.
 */
final class ObsidianNotes {

    static final String FENCE = "---";

    static final String ID = "factory-id";

    static final String CONTEXT = "factory-context";

    static final String STATUS = "factory-status";

    static final String CONFIDENCE = "factory-confidence";

    static final String IMPORTANCE = "factory-importance";

    static final String DECAY = "factory-decay";

    static final String LEVEL = "factory-level";

    static final String PINNED = "factory-pinned";

    static final String CREATED = "factory-created";

    static final String REVISED = "factory-revised";

    static final String DICE = "factory-dice";

    private static final YAMLMapper YAML = YAMLMapper.builder().disable(YAMLWriteFeature.SPLIT_LINES).build();

    private ObsidianNotes() {
    }

    /** The note for {@code proposition}; its body is the text followed by one line break. */
    static String write(Proposition proposition) {
        Map<String, Object> properties = new LinkedHashMap<>();
        properties.put(ID, proposition.getId());
        properties.put(CONTEXT, proposition.getContextIdValue());
        properties.put(STATUS, lower(proposition.getStatus()));
        properties.put(CONFIDENCE, proposition.getConfidence());
        properties.put(IMPORTANCE, proposition.getImportance());
        properties.put(DECAY, proposition.getDecay());
        properties.put(LEVEL, proposition.getLevel());
        properties.put(PINNED, proposition.getPinned());
        properties.put(CREATED, proposition.getCreated().toString());
        properties.put(REVISED, proposition.getRevised().toString());
        properties.put(DICE, PropositionCodec.write(proposition));
        properties.put("aliases", proposition.getMentions().stream().map(EntityMention::getSpan).distinct().toList());
        properties.put("tags", List.of("factory/" + lower(proposition.getStatus()),
                "factory/level-" + proposition.getLevel()));
        return YAML.writeValueAsString(properties) + FENCE + "\n" + proposition.getText() + "\n";
    }

    /**
     * The proposition a note holds, with what a person changed in Obsidian.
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

    /** {@code proposition} as last read at {@code at}. */
    static Proposition accessed(Proposition proposition, Instant at) {
        return rebuilt(proposition, proposition.getText(), proposition.getStatus(), proposition.getConfidence(),
                proposition.getImportance(), proposition.getDecay(), proposition.getPinned(), at);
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

    /** The body without the one line break that ends it, which an editor on Windows may have written as CRLF. */
    private static String body(String body) {
        if (body.endsWith("\r\n")) {
            return body.substring(0, body.length() - 2);
        }
        return body.endsWith("\n") ? body.substring(0, body.length() - 1) : body;
    }

    private static Proposition proposition(JsonNode properties, String text) {
        Proposition stored;
        try {
            stored = PropositionCodec.read(scalar(properties, DICE).asString());
        }
        catch (JacksonException | IllegalArgumentException ex) {
            throw new UnreadableNote(DICE + " is not a DICE proposition");
        }
        if (text.isBlank()) {
            throw new UnreadableNote("it has no statement");
        }
        PropositionStatus status = properties.has(STATUS) ? status(properties) : stored.getStatus();
        double confidence = properties.has(CONFIDENCE) ? unit(properties, CONFIDENCE) : stored.getConfidence();
        double importance = properties.has(IMPORTANCE) ? unit(properties, IMPORTANCE) : stored.getImportance();
        double decay = properties.has(DECAY) ? unit(properties, DECAY) : stored.getDecay();
        boolean pinned = properties.has(PINNED) ? flag(properties, PINNED) : stored.getPinned();
        if (text.equals(stored.getText()) && status == stored.getStatus() && confidence == stored.getConfidence()
                && importance == stored.getImportance() && decay == stored.getDecay() && pinned == stored.getPinned()) {
            return stored;
        }
        return rebuilt(stored, text, status, confidence, importance, decay, pinned, stored.getLastAccessed());
    }

    private static Proposition rebuilt(Proposition proposition, String text, PropositionStatus status,
            double confidence, double importance, double decay, boolean pinned, Instant lastAccessed) {
        return Proposition.create(proposition.getId(), proposition.getContextIdValue(), text,
                proposition.getMentions(), confidence, decay, importance, proposition.getReasoning(),
                proposition.getGrounding(), proposition.getCreated(), proposition.getRevised(), lastAccessed, status,
                proposition.getLevel(), proposition.getSourceIds(), proposition.getReinforceCount(),
                proposition.getMetadata(), proposition.getUri(), proposition.getTemporal(),
                proposition.getProvenanceEntries(), proposition.getContentRevised(), proposition.getMetadataRevised(),
                pinned);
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

    private static double unit(JsonNode properties, String name) {
        JsonNode value = scalar(properties, name);
        double number;
        if (value.isNumber()) {
            number = value.doubleValue();
        }
        else {
            try {
                number = Double.parseDouble(value.asString().strip());
            }
            catch (NumberFormatException ex) {
                throw new UnreadableNote(name + " is not a number");
            }
        }
        if (!(number >= 0 && number <= 1)) {
            throw new UnreadableNote(name + " lies in [0, 1], not " + number);
        }
        return number;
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

    private static PropositionStatus status(JsonNode properties) {
        String value = scalar(properties, STATUS).asString().strip().toUpperCase(Locale.ROOT);
        for (PropositionStatus constant : PropositionStatus.values()) {
            if (constant.name().equals(value)) {
                return constant;
            }
        }
        throw new UnreadableNote(STATUS + " is not one of " + Arrays.stream(PropositionStatus.values())
                .map(ObsidianNotes::lower).toList());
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
