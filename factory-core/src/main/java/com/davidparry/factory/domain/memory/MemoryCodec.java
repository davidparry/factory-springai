package com.davidparry.factory.domain.memory;

/**
 * Turns values into board payloads and back, and names the type each payload is stored under.
 *
 * <p>The type name is stored with every entry, so a typed read can pick out the entries of one type
 * and a decode can refuse an entry of the wrong one. Renaming a type therefore needs a migration of
 * the entries already stored under the old name.
 */
public interface MemoryCodec {

    /** The type name stored with every entry whose payload holds a {@code type}. */
    String typeOf(Class<?> type);

    /** The payload that stores {@code value} on the board. */
    String encode(Object value);

    /** Reads {@code entry}'s payload back as a {@code type}; fails if it was not stored as one. */
    <T> T decode(MemoryEntry entry, Class<T> type);

    /** An entry for {@code slice} that holds {@code value} under the name of its type. */
    default NewEntry entry(MemoryId slice, Object value) {
        return new NewEntry(slice, typeOf(value.getClass()), encode(value));
    }
}
