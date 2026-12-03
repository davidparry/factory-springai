package com.davidparry.factory.adapter.llm;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.core.Ordered;

import com.embabel.agent.spi.LlmService;
import com.embabel.agent.spi.support.springai.SpringAiLlmService;
import com.embabel.common.ai.model.DefaultOptionsConverter;
import com.embabel.common.ai.model.PricingModel;
import com.embabel.common.ai.model.RoleResolution;

import com.davidparry.factory.domain.agent.ModelRole;
import com.davidparry.factory.testsupport.ScriptedChatModel;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

class FactoryRoleResolverTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-01T10:00:00Z"), ZoneOffset.UTC);

    private static final ModelCatalog CATALOG = new ModelCatalog(Map.of(ModelRole.DESIGN,
            new ModelCatalog.Role(ModelSettings.of(ModelProvider.ANTHROPIC, "claude-sonnet-5-5"),
                    List.of(ModelSettings.of(ModelProvider.OLLAMA, "qwen3.6:35b"))),
            ModelRole.DECISION, new ModelCatalog.Role(ModelSettings.of(ModelProvider.OLLAMA, "qwen3:8b"), null)),
            Map.of());

    private final ModelServices services = new ModelServices(
            List.of(new Fixed(ModelProvider.ANTHROPIC), new Fixed(ModelProvider.OLLAMA)), Map.of());

    private final ModelCooldowns cooldowns = new ModelCooldowns(CLOCK, Duration.ofMinutes(1));

    private final InMemorySpendStore store = new InMemorySpendStore();

    private final SpendLedger spend = new SpendLedger(this.store, CLOCK,
            Map.of("claude-sonnet-5-5", new TokenBudget(100L, null, null)), Map.of(), Map.of());

    private final FactoryRoleResolver resolver = new FactoryRoleResolver(CATALOG,
            Map.of("design.components", ModelRole.DESIGN), this.services, this.cooldowns, this.spend);

    @Test
    void anOverrideForAnAgentNoPackDefinesIsRefused() {
        ModelCatalog catalog = new ModelCatalog(Map.of(ModelRole.DESIGN, CATALOG.role(ModelRole.DESIGN),
                ModelRole.DECISION, CATALOG.role(ModelRole.DECISION)),
                Map.of("design.nobody", ModelSettings.of(null, "gpt-5.5")));

        assertThatIllegalStateException()
                .isThrownBy(() -> new FactoryRoleResolver(catalog, Map.of("design.components", ModelRole.DESIGN),
                        this.services, this.cooldowns, this.spend))
                .withMessage("factory.models.agents names 'design.nobody', which no pack defines; the agents are "
                        + "[design.components]");
    }

    @Test
    void anAgentGetsItsRolesModelAsAServiceWithItsOptions() {
        RoleResolution resolution = this.resolver.resolve("design.components", null);

        assertThat(resolution).isInstanceOfSatisfying(RoleResolution.Service.class,
                service -> assertThat(service.getLlmService().getName()).isEqualTo("claude-sonnet-5-5"));
    }

    @Test
    void aModelRolesNameIsARoleToo() {
        assertThat(this.resolver.choose("decision")).hasValueSatisfying(choice -> {
            assertThat(choice.settings().model()).isEqualTo("qwen3:8b");
            assertThat(choice.role()).isEqualTo(ModelRole.DECISION);
        });
    }

    @Test
    void aRoleItDoesNotKnowIsLeftToTheNextResolver() {
        assertThat(this.resolver.resolve("summarizer", null)).isNull();
        assertThat(this.resolver.available("summarizer")).isEmpty();
        assertThat(this.resolver.overBudget("summarizer")).isEmpty();
    }

    @Test
    void aCoolingModelIsPassedOverAndTriedFirstWhenEveryOneIsCooling() {
        this.cooldowns.cool("claude-sonnet-5-5");

        assertThat(this.resolver.choose("design.components")).map(choice -> choice.settings().model())
                .hasValue("qwen3.6:35b");

        this.cooldowns.cool("qwen3.6:35b");

        assertThat(this.resolver.available("design.components")).isEmpty();
        assertThat(this.resolver.choose("design.components")).map(choice -> choice.settings().model())
                .hasValue("claude-sonnet-5-5");
    }

    @Test
    void aRoleIsOverBudgetOnlyOnceEveryCandidateHasUsedOneUp() {
        this.spend.record("design.components", "claude-sonnet-5-5", 150, 0);

        assertThat(this.resolver.overBudget("design.components")).isEmpty();
        assertThat(this.resolver.choose("design")).map(choice -> choice.settings().model()).hasValue("qwen3.6:35b");
    }

    @Test
    void aRoleWhoseOnlyModelIsOverBudgetNamesTheBudget() {
        FactoryRoleResolver judged = new FactoryRoleResolver(CATALOG, Map.of(), this.services, this.cooldowns,
                new SpendLedger(this.store, CLOCK, Map.of("qwen3:8b", new TokenBudget(10L, null, null)), Map.of(),
                        Map.of()));
        this.store.add("qwen3:8b", CLOCK.instant(), 20, 0);

        assertThat(judged.overBudget("decision")).hasValue(new FactoryRoleResolver.Spent("qwen3:8b", "token-budget"));
    }

    @Test
    void itGoesAheadOfEmbabelsOwnResolver() {
        assertThat(this.resolver.getOrder()).isEqualTo(Ordered.HIGHEST_PRECEDENCE + 100);
    }

    /** A provider whose models answer from a script. */
    private record Fixed(ModelProvider provider) implements ProviderModels {

        @Override
        public LlmService<?> build(ModelSettings settings, PricingModel pricing) {
            return new SpringAiLlmService(settings.model(), provider().name(), ScriptedChatModel.scripted(),
                    DefaultOptionsConverter.INSTANCE, null, List.of(), pricing);
        }
    }
}
