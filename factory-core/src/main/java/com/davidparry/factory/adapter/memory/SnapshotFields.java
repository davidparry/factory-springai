package com.davidparry.factory.adapter.memory;

import java.time.Instant;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

import org.springframework.http.MediaType;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import com.embabel.agent.core.AgentProcessStatusCode;
import com.embabel.agent.spi.persistence.SerializedAgentProcessSnapshot;

/**
 * An Embabel process snapshot as flat text fields, for a document or key-value backend: the
 * payload in Base64, the times in ISO-8601 and the metadata as a JSON object. A snapshot without a
 * parent has no {@value #PARENT_ID} field.
 */
public final class SnapshotFields {

    public static final String PROCESS_ID = "processId";

    public static final String PARENT_ID = "parentId";

    public static final String AGENT_NAME = "agentName";

    public static final String STATUS = "status";

    public static final String VERSION = "version";

    public static final String CONTENT_TYPE = "contentType";

    public static final String PAYLOAD = "payload";

    public static final String CREATED_AT = "createdAt";

    public static final String UPDATED_AT = "updatedAt";

    public static final String METADATA = "metadata";

    private static final JsonMapper JSON = JsonMapper.builder().build();

    private static final TypeReference<Map<String, String>> TEXTS = new TypeReference<>() {
    };

    private SnapshotFields() {
    }

    /** {@code snapshot} as fields, in a stable order. */
    public static Map<String, String> write(SerializedAgentProcessSnapshot snapshot) {
        Map<String, String> fields = head(snapshot);
        fields.put(PAYLOAD, Base64.getEncoder().encodeToString(snapshot.getPayload()));
        return fields;
    }

    /** Every field of {@code snapshot} but its payload, for a backend that keeps the payload apart. */
    public static Map<String, String> head(SerializedAgentProcessSnapshot snapshot) {
        Objects.requireNonNull(snapshot, "snapshot");
        Map<String, String> fields = new LinkedHashMap<>();
        fields.put(PROCESS_ID, snapshot.getProcessId());
        if (snapshot.getParentId() != null) {
            fields.put(PARENT_ID, snapshot.getParentId());
        }
        fields.put(AGENT_NAME, snapshot.getAgentName());
        fields.put(STATUS, snapshot.getStatus().name());
        fields.put(VERSION, Long.toString(snapshot.getVersion()));
        fields.put(CONTENT_TYPE, snapshot.getContentType().toString());
        fields.put(CREATED_AT, snapshot.getCreatedAt().toString());
        fields.put(UPDATED_AT, snapshot.getUpdatedAt().toString());
        fields.put(METADATA, JSON.writeValueAsString(snapshot.getMetadata()));
        return fields;
    }

    /** The snapshot {@link #write} wrote as {@code fields}; a field may be held as any object whose text is its value. */
    public static SerializedAgentProcessSnapshot read(Map<String, ?> fields) {
        Objects.requireNonNull(fields, "fields");
        return read(fields, Base64.getDecoder().decode(text(fields, PAYLOAD)));
    }

    /** The snapshot whose {@link #head} is {@code fields} and whose payload is {@code payload}. */
    public static SerializedAgentProcessSnapshot read(Map<String, ?> fields, byte[] payload) {
        Objects.requireNonNull(fields, "fields");
        Object parent = fields.get(PARENT_ID);
        Object metadata = fields.get(METADATA);
        return new SerializedAgentProcessSnapshot(text(fields, PROCESS_ID),
                parent == null || parent.toString().isEmpty() ? null : parent.toString(), text(fields, AGENT_NAME),
                AgentProcessStatusCode.valueOf(text(fields, STATUS)), Long.parseLong(text(fields, VERSION)),
                MediaType.parseMediaType(text(fields, CONTENT_TYPE)), payload,
                Instant.parse(text(fields, CREATED_AT)), Instant.parse(text(fields, UPDATED_AT)),
                metadata == null ? Map.of() : JSON.readValue(metadata.toString(), TEXTS));
    }

    private static String text(Map<String, ?> fields, String name) {
        Object value = fields.get(name);
        if (value == null) {
            throw new IllegalStateException("A stored snapshot has no " + name);
        }
        return value.toString();
    }
}
