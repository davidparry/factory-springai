package com.davidparry.factory.adapter.llm;

import java.util.Optional;

/**
 * Asks one provider what it reports about a model: its window and output limit, its capabilities,
 * the id its name resolves to and the build it serves. {@link ModelLimitsVerifier} compares the
 * answer with the model's profile; a bean of this type replaces the source its provider's
 * {@link ProviderSupport} offers.
 */
public interface ModelLimitsSource {

    /** The provider this source asks. */
    ModelProvider provider();

    /**
     * What the provider reports about {@code model}; empty when it publishes nothing about it, and
     * throws when the provider cannot be reached or has no model by that name.
     */
    Optional<DiscoveredLimits> discover(String model);
}
