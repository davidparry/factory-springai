package com.davidparry.factory.testsupport;

import java.util.Optional;
import java.util.Set;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;

import com.davidparry.factory.adapter.llm.DiscoveredLimits;
import com.davidparry.factory.adapter.llm.ModelLimitsSource;
import com.davidparry.factory.adapter.llm.ModelProfiles;
import com.davidparry.factory.adapter.llm.ModelProvider;

/**
 * Answers the model limits check from {@code models/profiles.yml}, so a Spring test runs the check
 * the local profile runs without asking Anthropic or Ollama. Every profiled model is verified: each
 * name is its own snapshot, and each serves the build its profile pins.
 */
@TestConfiguration(proxyBeanMethods = false)
public class OfflineModelLimits {

    @Bean
    ModelLimitsSource anthropicLimits(ModelProfiles profiles) {
        return new AsProfiled(ModelProvider.ANTHROPIC, profiles);
    }

    @Bean
    ModelLimitsSource ollamaLimits(ModelProfiles profiles) {
        return new AsProfiled(ModelProvider.OLLAMA, profiles);
    }

    private record AsProfiled(ModelProvider provider, ModelProfiles profiles) implements ModelLimitsSource {

        @Override
        public Optional<DiscoveredLimits> discover(String model) {
            return this.profiles.find(model).map(profile -> new DiscoveredLimits(profile.contextWindow(),
                    profile.maxOutputTokens(), Set.of(), model, profile.digest()));
        }
    }
}
