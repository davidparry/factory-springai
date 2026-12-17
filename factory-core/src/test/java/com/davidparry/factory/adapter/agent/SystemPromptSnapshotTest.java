package com.davidparry.factory.adapter.agent;

import java.util.Map;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;
import org.springframework.core.io.DefaultResourceLoader;

import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AgentPack;
import com.davidparry.factory.domain.agent.CompiledProfile;
import com.davidparry.factory.domain.agent.ProfileCompiler;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The shipped profile holds only hard constraints, so turning profiles on changes no prompt; a
 * project's overlay ends the prompts of the agents it names, and no other.
 */
class SystemPromptSnapshotTest {

    private final DefaultResourceLoader resources = new DefaultResourceLoader();

    private final ClasspathProfileLoader profiles = new ClasspathProfileLoader(this.resources, new ProfileCompiler());

    @Test
    void theShippedProfileLeavesEveryPromptAsItsPackWroteIt() {
        Map<AgentId, String> unprofiled = prompts(CompiledProfile.empty());

        assertThat(prompts(this.profiles.load(null))).isEqualTo(unprofiled).containsKeys(AgentId.READINESS,
                AgentId.REQUIREMENTS_CATALOG, AgentId.DESIGN_TECHNICAL, AgentId.MEMORY_SELECTOR);
    }

    @Test
    void aProjectsOverlayEndsThePromptsOfTheAgentsItNamesAndNoOther() {
        Map<AgentId, String> unprofiled = prompts(CompiledProfile.empty());
        Map<AgentId, String> ledger = prompts(this.profiles.load("ledger"));

        assertThat(ledger.get(AgentId.DESIGN_TECHNICAL)).isEqualTo(unprofiled.get(AgentId.DESIGN_TECHNICAL) + """


                ## Profile
                - Required: State every amount in minor units, such as cents, never as a decimal.
                - Default: Name the currency of every amount a change touches.""");
        ledger.remove(AgentId.DESIGN_TECHNICAL);
        unprofiled.remove(AgentId.DESIGN_TECHNICAL);
        assertThat(ledger).isEqualTo(unprofiled);
    }

    private Map<AgentId, String> prompts(CompiledProfile profile) {
        return new ClasspathAgentPackLoader(this.resources, profile).load().stream()
                .collect(Collectors.toMap(AgentPack::id, AgentPack::composedSystemPrompt));
    }
}
