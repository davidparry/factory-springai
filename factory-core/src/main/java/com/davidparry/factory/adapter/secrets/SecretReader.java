package com.davidparry.factory.adapter.secrets;

/**
 * Reads named secrets from one secret store, such as AWS Secrets Manager or Google Secret Manager.
 * A stored secret reads back exactly as stored, and {@code null} means the name is not there.
 */
public interface SecretReader {

    /** The value stored under {@code name}, or {@code null} when there is none. */
    String read(String name);
}
