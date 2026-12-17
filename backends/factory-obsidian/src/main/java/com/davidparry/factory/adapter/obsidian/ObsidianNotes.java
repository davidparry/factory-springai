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
import java.util.function.BiFunction;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.dataformat.yaml.YAMLMapper;
import tools.jackson.dataformat.yaml.YAMLWriteFeature;

import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.StepKey;
import com.davidparry.factory.domain.episodic.Episode;
import com.davidparry.factory.domain.episodic.EpisodeOutcome;
import com.davidparry.factory.domain.longterm.Authority;
import com.davidparry.factory.domain.longterm.KnowledgeType;
import com.davidparry.factory.domain.longterm.Proposition;
import com.davidparry.factory.domain.longterm.PropositionStatus;
import com.davidparry.factory.domain.longterm.SourceRef;
import com.davidparry.factory.domain.longterm.Validity;
import com.davidparry.factory.domain.memory.ContextId;
import com.davidparry.factory.domain.memory.MemoryScope;
import com.davidparry.factory.domain.memory.WorkId;

/**
 * A proposition as an Obsidian note: YAML properties between two {@code ---} lines, which Obsidian
 * shows as the note's properties, then the statement as the note's body, exactly as it was stated.
 * An episode is a note the same way, with its summary as the body and its lesson as a property.
 *
 * <p>Every property the factory reads carries a {@code factory-} prefix, so none collides with a
 * property type the vault already defines, such as {@code created} or {@code status}. Strings are
 * quoted, so YAML never reads one as a number, a boolean or null. {@code aliases} and {@code tags}
 * are written for Obsidian's quick switcher and tag pane and never read back. The last access time
 * is not in the note: the repository keeps it beside the notes, so reading a note never rewrites
 * it.
 *
 * <p>A source is {@code work#sequence}; one that shares an origin group with others has its group
 * under its {@code work#sequence} in {@code factory-origins}, a property written only when some
 * source has one. A note written before authority and validity were kept reads with its
 * producer's authority, holding since it was created.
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

    static final String AUTHORITY = "factory-authority";

    static final String VALID_FROM = "factory-valid-from";

    static final String VALID_TO = "factory-valid-to";

    static final String ORIGINS = "factory-origins";

    static final String TENANT = "factory-tenant";

    static final String FACTORY = "factory-factory";

    static final String PROJECT = "factory-project";

    static final String REPOSITORY = "factory-repository";

    static final String AGENT = "factory-agent";

    static final String CONTRACT_VERSION = "factory-contract-version";

    static final String WORK = "factory-work";

    static final String STEP = "factory-step";

    static final String FIRST_ATTEMPT = "factory-first-attempt";

    static final String LAST_ATTEMPT = "factory-last-attempt";

    static final String OUTCOME = "factory-outcome";

    static final String FAILURE_CLASS = "factory-failure-class";

    static final String EVIDENCE = "factory-evidence";

    static final String LESSON = "factory-lesson";

    static final String CONTEXTS = "factory-contexts";

    static final String ENDED = "factory-ended";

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
        properties.put(AUTHORITY, lower(proposition.authority()));
        properties.put(VALID_FROM, proposition.validity().from().toString());
        if (proposition.validity().to() != null) {
            properties.put(VALID_TO, proposition.validity().to().toString());
        }
        properties.put(SOURCES, proposition.sources().stream().map(ObsidianNotes::source).toList());
        Map<String, String> origins = new LinkedHashMap<>();
        for (SourceRef source : proposition.sources()) {
            if (!source.ownGroup()) {
                origins.put(source(source), source.originGroup());
            }
        }
        if (!origins.isEmpty()) {
            properties.put(ORIGINS, origins);
        }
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
        return read(note, ObsidianNotes::proposition);
    }

    /** The note for {@code episode}; its body is the summary followed by one line break. */
    static String write(Episode episode) {
        Map<String, Object> properties = new LinkedHashMap<>();
        properties.put(TENANT, episode.scope().tenant());
        properties.put(FACTORY, episode.scope().factory());
        properties.put(PROJECT, episode.scope().project());
        if (episode.scope().repository() != null) {
            properties.put(REPOSITORY, episode.scope().repository());
        }
        properties.put(AGENT, episode.agent().value());
        properties.put(CONTRACT_VERSION, episode.contractVersion());
        properties.put(WORK, episode.work().value());
        properties.put(STEP, episode.step().value());
        properties.put(FIRST_ATTEMPT, episode.firstAttempt());
        properties.put(LAST_ATTEMPT, episode.lastAttempt());
        properties.put(OUTCOME, lower(episode.outcome()));
        if (episode.failureClass() != null) {
            properties.put(FAILURE_CLASS, episode.failureClass());
        }
        properties.put(EVIDENCE, episode.evidence());
        if (episode.lesson() != null) {
            properties.put(LESSON, episode.lesson());
        }
        properties.put(CONTEXTS, episode.contexts().stream().map(ContextId::value).toList());
        properties.put(ENDED, episode.endedAt().toString());
        properties.put("tags", List.of("factory/episode", "factory/" + lower(episode.outcome())));
        return YAML.writeValueAsString(properties) + FENCE + "\n" + episode.summary() + "\n";
    }

    /**
     * The episode a note holds.
     *
     * @throws UnreadableNote when the note does not make an episode
     */
    static Episode readEpisode(String note) {
        return read(note, ObsidianNotes::episode);
    }

    private static <T> T read(String note, BiFunction<JsonNode, String, T> made) {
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
                return made.apply(properties(content.substring(firstBreak + 1, line)),
                        body(content.substring(end + 1)));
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
        if (!properties.isObject()) {
            throw new UnreadableNote("its properties are not a set of names and values");
        }
        return properties;
    }

    private static String body(String body) {
        return body.endsWith("\n") ? body.substring(0, body.length() - 1) : body;
    }

    private static Proposition proposition(JsonNode properties, String text) {
        try {
            Instant created = instant(properties, CREATED);
            return new Proposition(id(properties), new ContextId(text(properties, CONTEXT)),
                    text(properties, SUBJECT), text, choice(KnowledgeType.class, properties, TYPE),
                    number(properties, CONFIDENCE), number(properties, IMPORTANCE), number(properties, DECAY),
                    Math.toIntExact(whole(properties, LEVEL)), choice(PropositionStatus.class, properties, STATUS),
                    flag(properties, PINNED), Math.toIntExact(whole(properties, REINFORCED)), sources(properties),
                    text(properties, PRODUCER), created, instant(properties, REVISED), null,
                    present(properties, AUTHORITY) ? choice(Authority.class, properties, AUTHORITY) : null,
                    new Validity(present(properties, VALID_FROM) ? instant(properties, VALID_FROM) : created,
                            present(properties, VALID_TO) ? instant(properties, VALID_TO) : null));
        }
        catch (ArithmeticException ex) {
            throw new UnreadableNote("a count in its properties is too large");
        }
        catch (IllegalArgumentException ex) {
            throw new UnreadableNote(ex.getMessage());
        }
    }

    private static Episode episode(JsonNode properties, String summary) {
        try {
            List<Long> evidence = new ArrayList<>();
            for (JsonNode sequence : items(properties, EVIDENCE)) {
                evidence.add(wholeNumber(sequence, EVIDENCE));
            }
            List<ContextId> contexts = new ArrayList<>();
            for (JsonNode context : items(properties, CONTEXTS)) {
                contexts.add(new ContextId(context.asString()));
            }
            MemoryScope scope = new MemoryScope(text(properties, TENANT), text(properties, FACTORY),
                    text(properties, PROJECT), optional(properties, REPOSITORY));
            return new Episode(scope, new AgentId(text(properties, AGENT)),
                    Math.toIntExact(whole(properties, CONTRACT_VERSION)), new WorkId(text(properties, WORK)),
                    new StepKey(text(properties, STEP)), Math.toIntExact(whole(properties, FIRST_ATTEMPT)),
                    Math.toIntExact(whole(properties, LAST_ATTEMPT)),
                    choice(EpisodeOutcome.class, properties, OUTCOME), optional(properties, FAILURE_CLASS), evidence,
                    summary, optional(properties, LESSON), contexts, instant(properties, ENDED));
        }
        catch (ArithmeticException ex) {
            throw new UnreadableNote("a count in its properties is too large");
        }
        catch (IllegalArgumentException ex) {
            throw new UnreadableNote(ex.getMessage());
        }
    }

    /** A list's items; a single value is a list of one, as Obsidian may write it, and a missing list is empty. */
    private static List<JsonNode> items(JsonNode properties, String name) {
        JsonNode value = properties.get(name);
        if (value == null || value.isNull()) {
            return List.of();
        }
        if (value.isValueNode()) {
            return List.of(value);
        }
        if (!value.isArray()) {
            throw new UnreadableNote(name + " is not a list");
        }
        List<JsonNode> items = new ArrayList<>(value.size());
        for (int i = 0; i < value.size(); i++) {
            if (!value.get(i).isValueNode()) {
                throw new UnreadableNote(name + " holds an item that is not a single value");
            }
            items.add(value.get(i));
        }
        return items;
    }

    private static String optional(JsonNode properties, String name) {
        return present(properties, name) ? text(properties, name) : null;
    }

    private static boolean present(JsonNode properties, String name) {
        JsonNode value = properties.get(name);
        return value != null && !value.isNull();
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
        return wholeNumber(scalar(properties, name), name);
    }

    private static long wholeNumber(JsonNode value, String name) {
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
        Map<String, String> origins = origins(properties);
        JsonNode value = properties.get(SOURCES);
        if (value == null || value.isNull()) {
            return List.of();
        }
        if (value.isValueNode()) {
            return List.of(source(value.asString(), origins));
        }
        if (!value.isArray()) {
            throw new UnreadableNote(SOURCES + " is not a list");
        }
        List<SourceRef> sources = new ArrayList<>(value.size());
        for (int i = 0; i < value.size(); i++) {
            sources.add(source(value.get(i).asString(), origins));
        }
        return sources;
    }

    /** The origin group of each source that has one other than its own, by {@code work#sequence}. */
    private static Map<String, String> origins(JsonNode properties) {
        if (!present(properties, ORIGINS)) {
            return Map.of();
        }
        JsonNode value = properties.get(ORIGINS);
        if (!value.isObject()) {
            throw new UnreadableNote(ORIGINS + " is not a set of names and values");
        }
        Map<String, String> origins = new LinkedHashMap<>();
        for (Map.Entry<String, JsonNode> origin : value.properties()) {
            if (!origin.getValue().isValueNode()) {
                throw new UnreadableNote(ORIGINS + " holds a group that is not a single value");
            }
            origins.put(origin.getKey(), origin.getValue().asString());
        }
        return origins;
    }

    private static String source(SourceRef source) {
        return source.work().value() + "#" + source.sequence();
    }

    /** {@code work#sequence}, split at the last {@code #} because a work id may hold any character. */
    private static SourceRef source(String value, Map<String, String> origins) {
        int hash = value.lastIndexOf('#');
        if (hash < 1) {
            throw new UnreadableNote(SOURCES + " holds an entry that is not work#sequence");
        }
        try {
            WorkId work = new WorkId(value.substring(0, hash));
            long sequence = Long.parseLong(value.substring(hash + 1).strip());
            return new SourceRef(work, sequence, origins.get(work.value() + "#" + sequence));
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
