package com.davidparry.factory.config;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.model.chat.client.autoconfigure.ChatClientBuilderConfigurer;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.core.io.DefaultResourceLoader;

import com.davidparry.factory.adapter.llm.ChatModelRegistry;
import com.davidparry.factory.adapter.llm.GuardedChatClientFactory;
import com.davidparry.factory.adapter.llm.ModelProfiles;
import com.davidparry.factory.adapter.llm.ModelProvider;
import com.davidparry.factory.adapter.llm.Providers;
import com.davidparry.factory.adapter.llm.SpendStore;
import com.davidparry.factory.adapter.llm.TokenLedger;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.testsupport.OfflineProviders;
import com.davidparry.factory.testsupport.ScriptedChatModel;

import static org.assertj.core.api.Assertions.assertThat;

class ChatModelConfigTest {

    private static final ModelsProperties.Role LOCAL = new ModelsProperties.Role(ModelProvider.OLLAMA,
            "qwen3:8b-q4_K_M", null, null, null, null, 512, null, null, null, null, null, null, null);

    private final ChatModelConfig config = new ChatModelConfig();

    @Test
    void anInjectedChatClientBuilderTalksToTheDesignModel() {
        ScriptedChatModel model = ScriptedChatModel.scripted().respondsWith("ready");

        new ApplicationContextRunner()
                .withBean(ChatModelRegistry.class, () -> new ChatModelRegistry(Map.of(ModelProvider.OLLAMA, model)))
                .withBean(Providers.class, OfflineProviders::all)
                .withBean(ModelsProperties.class,
                        () -> new ModelsProperties(null, LOCAL, LOCAL, null, null, null, null, null, null, null, null))
                .withBean(ModelProfiles.class,
                        () -> ModelProfiles.load(new DefaultResourceLoader().getResource(ModelProfiles.SEEDS), Map.of()))
                .withBean(ChatClientBuilderConfigurer.class, ChatClientBuilderConfigurer::new)
                .withBean(GuardedChatClientFactory.class)
                .run(context -> {
                    ChatClient.Builder builder = this.config
                            .chatClientBuilder(context.getBean(GuardedChatClientFactory.class));

                    assertThat(builder.build().prompt().user("ready?").call().content()).isEqualTo("ready");
                });
    }

    @Test
    void aSharedSpendBackendKeepsTheLedgerInItsStore() {
        List<SpendStore.Entry> rows = new ArrayList<>();
        SpendStore store = new SpendStore() {

            @Override
            public void add(String key, Instant at, long tokens, long costMicros) {
                rows.add(new Entry(at, tokens, costMicros));
            }

            @Override
            public List<Entry> since(String key, Instant since) {
                return rows;
            }
        };
        Instant at = Instant.parse("2026-11-23T12:00:00Z");

        TokenLedger ledger = this.config.sharedTokenLedger(store);
        ledger.record(AgentId.READINESS, "local", 10, 20, at);

        assertThat(rows).isNotEmpty();
        assertThat(ledger.spentSince("local", at).tokens()).isEqualTo(rows.stream().mapToLong(SpendStore.Entry::tokens)
                .sum());
    }
}
