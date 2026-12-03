package com.davidparry.factory.adapter.longterm;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Base64;

import tools.jackson.databind.json.JsonMapper;
import tools.jackson.module.kotlin.KotlinModule;

import com.embabel.dice.proposition.Proposition;

/**
 * A DICE proposition as the JSON document a backend stores, and an embedding as the Base64 of its
 * floats, little-endian; both read back as they were written.
 */
public final class PropositionCodec {

    private static final JsonMapper JSON = JsonMapper.builder().addModule(new KotlinModule.Builder().build()).build();

    private PropositionCodec() {
    }

    public static String write(Proposition proposition) {
        return JSON.writeValueAsString(proposition);
    }

    public static Proposition read(String document) {
        return JSON.readValue(document, Proposition.class);
    }

    /** {@code embedding} as text, or {@code null} when there is none. */
    public static String vector(float[] embedding) {
        if (embedding == null) {
            return null;
        }
        ByteBuffer bytes = ByteBuffer.allocate(embedding.length * Float.BYTES).order(ByteOrder.LITTLE_ENDIAN);
        bytes.asFloatBuffer().put(embedding);
        return Base64.getEncoder().encodeToString(bytes.array());
    }

    /** The embedding {@link #vector(float[])} wrote, or {@code null} when it wrote none. */
    public static float[] vector(String encoded) {
        if (encoded == null || encoded.isEmpty()) {
            return null;
        }
        ByteBuffer bytes = ByteBuffer.wrap(Base64.getDecoder().decode(encoded)).order(ByteOrder.LITTLE_ENDIAN);
        float[] embedding = new float[bytes.remaining() / Float.BYTES];
        bytes.asFloatBuffer().get(embedding);
        return embedding;
    }
}
