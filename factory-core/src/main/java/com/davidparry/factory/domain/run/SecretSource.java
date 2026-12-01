package com.davidparry.factory.domain.run;

/**
 * Resolves a named secret to its value. With the secrets backend {@code local}, the default, it
 * reads the process environment; any other backend reads the secret store its module supplies. A
 * missing or blank secret fails with an {@link IllegalStateException} that names it, and a blank
 * name is refused.
 *
 * <p>Nothing in the running factory resolves a secret through it: the model API keys come from the
 * {@code spring.ai.*.api-key} properties.
 */
public interface SecretSource {

    /** The value of the secret called {@code name}. */
    String resolve(String name);
}
