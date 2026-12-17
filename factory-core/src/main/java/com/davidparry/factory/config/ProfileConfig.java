package com.davidparry.factory.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ResourceLoader;

import com.davidparry.factory.adapter.agent.ClasspathProfileLoader;
import com.davidparry.factory.domain.agent.CompiledProfile;
import com.davidparry.factory.domain.agent.ProfileCompiler;

/**
 * The profile every agent pack is composed with. Its rules reach a prompt only as the instructions
 * of a required procedure, a default or a preference; a hard constraint names the checks that
 * enforce it, and the factory does not start until each of them is bound to its agent.
 */
@Configuration(proxyBeanMethods = false)
public class ProfileConfig {

    /** Composes the packs with the profiles on the classpath; off unless set. */
    static final String PROFILES = "factory.memory.v2.profiles.enabled";

    /** The project whose overlay is laid on the factory's defaults; none when blank. */
    static final String PROJECT = "factory.memory.v2.profiles.project";

    /**
     * None unless {@code factory.memory.v2.profiles.enabled} is set; then {@code profiles/factory.yml},
     * with the overlay of the {@code factory.memory.v2.profiles.project} when one is named.
     */
    @Bean
    CompiledProfile compiledProfile(ResourceLoader resourceLoader, @Value("${" + PROFILES + ":false}") boolean enabled,
            @Value("${" + PROJECT + ":}") String project) {
        return enabled ? new ClasspathProfileLoader(resourceLoader, new ProfileCompiler()).load(project)
                : CompiledProfile.empty();
    }
}
