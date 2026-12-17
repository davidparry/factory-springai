package com.davidparry.factory.adapter.memory;

import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.util.UUID;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.StepKey;
import com.davidparry.factory.domain.episodic.Episode;
import com.davidparry.factory.domain.episodic.EpisodeOutcome;
import com.davidparry.factory.domain.episodic.EpisodeQuery;
import com.davidparry.factory.domain.longterm.Authority;
import com.davidparry.factory.domain.longterm.KnowledgeType;
import com.davidparry.factory.domain.longterm.Proposition;
import com.davidparry.factory.domain.longterm.PropositionStatus;
import com.davidparry.factory.domain.longterm.SourceRef;
import com.davidparry.factory.domain.longterm.Validity;
import com.davidparry.factory.domain.memory.ContextEntry;
import com.davidparry.factory.domain.memory.ContextId;
import com.davidparry.factory.domain.memory.EntryRef;
import com.davidparry.factory.domain.memory.MemoryEntry;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.MemoryScope;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.memory.TextDigest;
import com.davidparry.factory.domain.memory.WorkId;

/**
 * Board entries, context entries, propositions and episodes as plain field maps, so every document
 * backend stores the same fields under the same names. Values are strings, numbers, booleans and
 * lists of them or of maps. Each {@link Instant} is an ISO-8601 string, which keeps every digit it
 * has; a number is read back from any {@link Number} the backend returns, or from the number
 * written as text.
 */
public final class MemoryDocuments {

    private MemoryDocuments() {
    }

    public static Map<String, Object> entry(MemoryEntry entry) {
        Map<String, Object> fields = new LinkedHashMap<>();
        fields.put("work", entry.work().value());
        fields.put("sequence", entry.sequence());
        fields.put("slice", entry.slice().value());
        fields.put("type", entry.type());
        fields.put("payload", entry.payload());
        fields.put("producerKind", entry.producer().kind().name());
        fields.put("producerName", entry.producer().name());
        fields.put("recordedAt", entry.recordedAt().toString());
        fields.put("hidden", entry.hidden());
        return fields;
    }

    public static MemoryEntry entry(Map<String, ?> fields) {
        return new MemoryEntry(new WorkId(text(fields, "work")), number(fields, "sequence").longValue(),
                new MemoryId(text(fields, "slice")), text(fields, "type"), text(fields, "payload"),
                new Producer(Producer.Kind.valueOf(text(fields, "producerKind")), text(fields, "producerName")),
                Instant.parse(text(fields, "recordedAt")), flag(fields, "hidden"));
    }

    public static Map<String, Object> contextEntry(ContextEntry entry) {
        Map<String, Object> fields = new LinkedHashMap<>();
        fields.put("slice", entry.slice().value());
        fields.put("type", entry.type());
        fields.put("payload", entry.payload());
        fields.put("producer", entry.producer());
        fields.put("addedAtMillis", entry.addedAtMillis());
        if (entry.origin() != null) {
            fields.put("originWork", entry.origin().work().value());
            fields.put("originSequence", entry.origin().sequence());
        }
        return fields;
    }

    /** The context entry {@code fields} hold; one stored before origins were kept has none. */
    public static ContextEntry contextEntry(Map<String, ?> fields) {
        EntryRef origin = fields.get("originWork") == null ? null
                : new EntryRef(new WorkId(text(fields, "originWork")), number(fields, "originSequence").longValue());
        return new ContextEntry(new MemoryId(text(fields, "slice")), text(fields, "type"), text(fields, "payload"),
                text(fields, "producer"), number(fields, "addedAtMillis").longValue(), origin);
    }

    /**
     * The same key for two entries exactly when {@link ContextEntry#sameContentAs} holds, so a store
     * can refuse a second copy natively: as a set member, a unique index or a document id.
     */
    public static String contentKey(ContextEntry entry) {
        return digest(List.of(entry.slice().value(), entry.type(), entry.payload()));
    }

    public static Map<String, Object> proposition(Proposition proposition) {
        Map<String, Object> fields = new LinkedHashMap<>();
        fields.put("id", proposition.id().toString());
        fields.put("context", proposition.context().value());
        fields.put("subject", proposition.subject());
        fields.put("text", proposition.text());
        fields.put("type", proposition.type().name());
        fields.put("confidence", proposition.confidence());
        fields.put("importance", proposition.importance());
        fields.put("decay", proposition.decay());
        fields.put("level", proposition.level());
        fields.put("status", proposition.status().name());
        fields.put("pinned", proposition.pinned());
        fields.put("reinforceCount", proposition.reinforceCount());
        List<Map<String, Object>> sources = new ArrayList<>();
        for (SourceRef source : proposition.sources()) {
            Map<String, Object> ref = new LinkedHashMap<>();
            ref.put("work", source.work().value());
            ref.put("sequence", source.sequence());
            ref.put("originGroup", source.originGroup());
            sources.add(ref);
        }
        fields.put("sources", sources);
        fields.put("producer", proposition.producer());
        fields.put("created", proposition.created().toString());
        fields.put("revised", proposition.revised().toString());
        fields.put("lastAccessed", proposition.lastAccessed().toString());
        fields.put("authority", proposition.authority().name());
        fields.put("validFrom", proposition.validity().from().toString());
        if (proposition.validity().to() != null) {
            fields.put("validTo", proposition.validity().to().toString());
        }
        return fields;
    }

    /**
     * The proposition {@code fields} hold. One stored before authority and validity were kept takes
     * its producer's authority and holds from its creation; a source without an origin group is its
     * own.
     */
    public static Proposition proposition(Map<String, ?> fields) {
        List<SourceRef> sources = new ArrayList<>();
        if (fields.get("sources") instanceof List<?> refs) {
            for (Object ref : refs) {
                if (ref instanceof Map<?, ?> source) {
                    @SuppressWarnings("unchecked")
                    Map<String, ?> values = (Map<String, ?>) source;
                    sources.add(new SourceRef(new WorkId(text(values, "work")), number(values, "sequence").longValue(),
                            values.get("originGroup") == null ? null : text(values, "originGroup")));
                }
            }
        }
        Instant created = Instant.parse(text(fields, "created"));
        Validity validity = new Validity(fields.get("validFrom") == null ? created : Instant.parse(text(fields, "validFrom")),
                fields.get("validTo") == null ? null : Instant.parse(text(fields, "validTo")));
        return new Proposition(UUID.fromString(text(fields, "id")), new ContextId(text(fields, "context")),
                text(fields, "subject"), text(fields, "text"), KnowledgeType.valueOf(text(fields, "type")),
                number(fields, "confidence").doubleValue(), number(fields, "importance").doubleValue(),
                number(fields, "decay").doubleValue(), number(fields, "level").intValue(),
                PropositionStatus.valueOf(text(fields, "status")), flag(fields, "pinned"),
                number(fields, "reinforceCount").intValue(), sources, text(fields, "producer"), created,
                Instant.parse(text(fields, "revised")), Instant.parse(text(fields, "lastAccessed")),
                fields.get("authority") == null ? null : Authority.valueOf(text(fields, "authority")), validity);
    }

    /**
     * The episode's fields, with its {@code id}, the {@code partition} every episode one query reads
     * shares, and the {@code recencyKey} a store sorts that partition by. A repository, failure class
     * or lesson that the episode lacks is left out.
     */
    public static Map<String, Object> episode(Episode episode) {
        Map<String, Object> fields = new LinkedHashMap<>();
        fields.put("id", episode.id());
        fields.put("partition", partition(episode.scope(), episode.agent(), episode.contractVersion()));
        fields.put("recencyKey", recencyKey(episode));
        fields.put("tenant", episode.scope().tenant());
        fields.put("factory", episode.scope().factory());
        fields.put("project", episode.scope().project());
        putPresent(fields, "repository", episode.scope().repository());
        fields.put("agent", episode.agent().value());
        fields.put("contractVersion", episode.contractVersion());
        fields.put("work", episode.work().value());
        fields.put("step", episode.step().value());
        fields.put("firstAttempt", episode.firstAttempt());
        fields.put("lastAttempt", episode.lastAttempt());
        fields.put("outcome", episode.outcome().name());
        putPresent(fields, "failureClass", episode.failureClass());
        fields.put("evidence", episode.evidence());
        fields.put("summary", episode.summary());
        putPresent(fields, "lesson", episode.lesson());
        fields.put("contexts", episode.contexts().stream().map(ContextId::value).toList());
        fields.put("endedAt", episode.endedAt().toString());
        return fields;
    }

    /** The episode {@code fields} hold; the id, partition and recency key follow from the rest. */
    public static Episode episode(Map<String, ?> fields) {
        List<ContextId> contexts = new ArrayList<>();
        for (Object context : list(fields, "contexts")) {
            contexts.add(new ContextId(context.toString()));
        }
        List<Long> evidence = new ArrayList<>();
        for (Object sequence : list(fields, "evidence")) {
            evidence.add(number(sequence, "evidence").longValue());
        }
        return new Episode(new MemoryScope(text(fields, "tenant"), text(fields, "factory"), text(fields, "project"),
                present(fields, "repository")), new AgentId(text(fields, "agent")),
                number(fields, "contractVersion").intValue(), new WorkId(text(fields, "work")),
                new StepKey(text(fields, "step")), number(fields, "firstAttempt").intValue(),
                number(fields, "lastAttempt").intValue(), EpisodeOutcome.valueOf(text(fields, "outcome")),
                present(fields, "failureClass"), evidence, text(fields, "summary"), present(fields, "lesson"),
                contexts, Instant.parse(text(fields, "endedAt")));
    }

    /** The {@code partition} of every episode the query reads: its tenant, factory, project, agent and version. */
    public static String episodePartition(EpisodeQuery query) {
        return partition(query.scope(), query.agent(), query.contractVersion());
    }

    /**
     * Text that sorts episodes in {@link Episode#NEWEST_FIRST} order: twenty digits that fall as the
     * end rises, to the microsecond, then the id. Episodes that ended in one microsecond sort by id.
     */
    public static String recencyKey(Episode episode) {
        long micros = ChronoUnit.MICROS.between(Instant.EPOCH, episode.endedAt());
        // As an unsigned number this falls as the end rises, before 1970 as well as after.
        String descending = Long.toUnsignedString(Long.MAX_VALUE - micros);
        return "0".repeat(20 - descending.length()) + descending + "|" + episode.id();
    }

    private static String partition(MemoryScope scope, AgentId agent, int contractVersion) {
        return digest(List.of(scope.tenant(), scope.factory(), scope.project(), agent.value(),
                Integer.toString(contractVersion)));
    }

    /** The SHA-256 of the parts, each led by its length, so no shift of a boundary gives the same digest. */
    private static String digest(List<String> parts) {
        ByteArrayOutputStream content = new ByteArrayOutputStream();
        for (String part : parts) {
            byte[] bytes = part.getBytes(StandardCharsets.UTF_8);
            content.writeBytes((bytes.length + ":").getBytes(StandardCharsets.UTF_8));
            content.writeBytes(bytes);
        }
        return TextDigest.sha256(content.toByteArray());
    }

    private static void putPresent(Map<String, Object> fields, String name, String value) {
        if (value != null) {
            fields.put(name, value);
        }
    }

    private static String present(Map<String, ?> fields, String name) {
        return fields.get(name) == null ? null : text(fields, name);
    }

    private static List<?> list(Map<String, ?> fields, String name) {
        if (fields.get(name) instanceof List<?> values) {
            return values;
        }
        throw new IllegalStateException("A stored memory document has no list " + name);
    }

    private static String text(Map<String, ?> fields, String name) {
        Object value = fields.get(name);
        if (value == null) {
            throw new IllegalStateException("A stored memory document has no " + name);
        }
        return value.toString();
    }

    private static Number number(Map<String, ?> fields, String name) {
        return number(fields.get(name), name);
    }

    private static Number number(Object value, String name) {
        if (value instanceof Number number) {
            return number;
        }
        if (value instanceof String digits) {
            return new BigDecimal(digits);
        }
        throw new IllegalStateException("A stored memory document has no number " + name);
    }

    private static boolean flag(Map<String, ?> fields, String name) {
        Object value = fields.get(name);
        return value instanceof Boolean bool ? bool : Boolean.parseBoolean(String.valueOf(value));
    }
}
