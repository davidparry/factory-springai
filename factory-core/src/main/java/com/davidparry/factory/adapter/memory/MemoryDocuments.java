package com.davidparry.factory.adapter.memory;

import java.math.BigDecimal;
import java.util.UUID;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.davidparry.factory.domain.longterm.KnowledgeType;
import com.davidparry.factory.domain.longterm.Proposition;
import com.davidparry.factory.domain.longterm.PropositionStatus;
import com.davidparry.factory.domain.longterm.SourceRef;
import com.davidparry.factory.domain.memory.ContextEntry;
import com.davidparry.factory.domain.memory.ContextId;
import com.davidparry.factory.domain.memory.MemoryEntry;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.memory.WorkId;

/**
 * Board entries, context entries and propositions as plain field maps, so every document backend
 * stores the same fields under the same names. Values are strings, numbers, booleans and lists of
 * maps. Each {@link Instant} is an ISO-8601 string, which keeps every digit it has; a number is
 * read back from any {@link Number} the backend returns, or from the number written as text.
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
        return fields;
    }

    public static ContextEntry contextEntry(Map<String, ?> fields) {
        return new ContextEntry(new MemoryId(text(fields, "slice")), text(fields, "type"), text(fields, "payload"),
                text(fields, "producer"), number(fields, "addedAtMillis").longValue());
    }

    /**
     * The same key for two entries exactly when {@link ContextEntry#sameContentAs} holds, so a store
     * can refuse a second copy natively: as a set member, a unique index or a document id.
     */
    public static String contentKey(ContextEntry entry) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            for (String part : List.of(entry.slice().value(), entry.type(), entry.payload())) {
                byte[] bytes = part.getBytes(StandardCharsets.UTF_8);
                digest.update(Integer.toString(bytes.length).getBytes(StandardCharsets.UTF_8));
                digest.update((byte) ':');
                digest.update(bytes);
            }
            return HexFormat.of().formatHex(digest.digest());
        }
        catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 is missing from this JVM", ex);
        }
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
            sources.add(ref);
        }
        fields.put("sources", sources);
        fields.put("producer", proposition.producer());
        fields.put("created", proposition.created().toString());
        fields.put("revised", proposition.revised().toString());
        fields.put("lastAccessed", proposition.lastAccessed().toString());
        return fields;
    }

    public static Proposition proposition(Map<String, ?> fields) {
        List<SourceRef> sources = new ArrayList<>();
        if (fields.get("sources") instanceof List<?> refs) {
            for (Object ref : refs) {
                if (ref instanceof Map<?, ?> source) {
                    @SuppressWarnings("unchecked")
                    Map<String, ?> values = (Map<String, ?>) source;
                    sources.add(new SourceRef(new WorkId(text(values, "work")), number(values, "sequence").longValue()));
                }
            }
        }
        return new Proposition(UUID.fromString(text(fields, "id")), new ContextId(text(fields, "context")),
                text(fields, "subject"), text(fields, "text"), KnowledgeType.valueOf(text(fields, "type")),
                number(fields, "confidence").doubleValue(), number(fields, "importance").doubleValue(),
                number(fields, "decay").doubleValue(), number(fields, "level").intValue(),
                PropositionStatus.valueOf(text(fields, "status")), flag(fields, "pinned"),
                number(fields, "reinforceCount").intValue(), sources, text(fields, "producer"),
                Instant.parse(text(fields, "created")), Instant.parse(text(fields, "revised")),
                Instant.parse(text(fields, "lastAccessed")));
    }

    private static String text(Map<String, ?> fields, String name) {
        Object value = fields.get(name);
        if (value == null) {
            throw new IllegalStateException("A stored memory document has no " + name);
        }
        return value.toString();
    }

    private static Number number(Map<String, ?> fields, String name) {
        Object value = fields.get(name);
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
