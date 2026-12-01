package com.davidparry.factory.testsupport;

import java.net.URL;
import java.net.URLClassLoader;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.core.io.DefaultResourceLoader;

import com.davidparry.factory.adapter.agent.ClasspathAgentPackLoader;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.HumanRulebook;
import com.davidparry.factory.domain.agent.HumanRules;

/**
 * The human blocks of the fixture packs under {@code hitl-packs/agents/}, read by the real loader,
 * in place of the shipped packs' blocks for the agents a test turns on. The shipped packs ask
 * nobody, and every test in one application shares its rulebook, so each agent's rules stay off
 * until a test asks for them.
 */
public final class FixtureHumanRules implements HumanRulebook {

    private final Map<AgentId, HumanRules> fixture = HumanRulebook.of(packs().load()).all();

    private volatile Set<AgentId> on = Set.of();

    /** Turns on the rules of {@code agent}'s fixture pack. */
    public void ask(AgentId agent) {
        if (!this.fixture.containsKey(agent)) {
            throw new IllegalArgumentException("No fixture pack under hitl-packs/agents/ has rules for " + agent);
        }
        Set<AgentId> next = new HashSet<>(this.on);
        next.add(agent);
        this.on = Set.copyOf(next);
    }

    /** Back to the shipped packs' rules, which ask nobody. */
    public void off() {
        this.on = Set.of();
    }

    @Override
    public HumanRules rules(AgentId agent) {
        Objects.requireNonNull(agent, "agent");
        return this.on.contains(agent) ? this.fixture.get(agent) : HumanRules.none();
    }

    @Override
    public Map<AgentId, HumanRules> all() {
        Set<AgentId> asking = this.on;
        return asking.stream().collect(Collectors.toUnmodifiableMap(agent -> agent, this.fixture::get));
    }

    private static ClasspathAgentPackLoader packs() {
        URL root = FixtureHumanRules.class.getClassLoader().getResource("hitl-packs/");
        if (root == null) {
            throw new IllegalStateException("hitl-packs/ is not on the test classpath");
        }
        return new ClasspathAgentPackLoader(new DefaultResourceLoader(new URLClassLoader(new URL[] { root }, null)));
    }

    /** The fixture rulebook, ahead of the one the shipped packs give. */
    @TestConfiguration(proxyBeanMethods = false)
    public static class Beans {

        @Bean
        @Primary
        FixtureHumanRules fixtureHumanRules() {
            return new FixtureHumanRules();
        }
    }
}
