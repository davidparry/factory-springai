package com.davidparry.factory.adapter.memory;

import java.util.Objects;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.MapperFeature;
import tools.jackson.databind.json.JsonMapper;

import com.davidparry.factory.domain.memory.MemoryCodec;
import com.davidparry.factory.domain.memory.MemoryEntry;

/**
 * Stores records as JSON and strings as they are, so a slice of plain text reads the same in a
 * prompt as in a table browser. The type name is the simple class name.
 *
 * <p>Payloads keep the format Jackson 2 gave them, keys in declaration order and enums by name, and
 * a value with nothing to write is refused: boards written before still have to read, and a prompt
 * shows a record's fields in the order the record declares them. Enum names are read in any case,
 * since older boards hold readiness statuses as the judge wrote them.
 *
 * <p>Error messages name the work, entry and type but never the payload, which can be requirement
 * text.
 */
public class JsonMemoryCodec implements MemoryCodec {

    private final JsonMapper mapper;

    public JsonMemoryCodec(JsonMapper mapper) {
        this.mapper = Objects.requireNonNull(mapper, "mapper").rebuild().configureForJackson2()
                .enable(MapperFeature.ACCEPT_CASE_INSENSITIVE_ENUMS).build();
    }

    @Override
    public String typeOf(Class<?> type) {
        return Objects.requireNonNull(type, "type").getSimpleName();
    }

    @Override
    public String encode(Object value) {
        Objects.requireNonNull(value, "value");
        if (value instanceof String text) {
            return text;
        }
        try {
            return this.mapper.writeValueAsString(value);
        }
        catch (JacksonException ex) {
            throw new IllegalStateException("Could not encode a %s for the board".formatted(typeOf(value.getClass())),
                    ex);
        }
    }

    @Override
    public <T> T decode(MemoryEntry entry, Class<T> type) {
        Objects.requireNonNull(entry, "entry");
        String expected = typeOf(type);
        if (!expected.equals(entry.type())) {
            throw new IllegalArgumentException("Entry %d of work '%s' is a %s, not a %s".formatted(entry.sequence(),
                    entry.work(), entry.type(), expected));
        }
        if (type == String.class) {
            return type.cast(entry.payload());
        }
        try {
            return this.mapper.readValue(entry.payload(), type);
        }
        catch (JacksonException ex) {
            throw new IllegalStateException("Entry %d of work '%s' is not a readable %s".formatted(entry.sequence(),
                    entry.work(), expected), ex);
        }
    }
}
