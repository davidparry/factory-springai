package com.davidparry.factory.adapter.llm;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import com.sun.net.httpserver.HttpServer;
import io.micrometer.observation.ObservationRegistry;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.ollama.api.OllamaApi;
import org.springframework.ai.ollama.api.OllamaChatOptions;
import org.springframework.ai.ollama.api.ThinkOption;
import org.springframework.ai.retry.TransientAiException;
import org.springframework.web.client.RestClient;

import com.embabel.agent.spi.support.springai.SpringAiLlmService;
import com.embabel.common.ai.model.LlmOptions;
import com.embabel.common.ai.model.PricingModel;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

class OllamaModelsTest {

    @Test
    @Timeout(value = 30, unit = TimeUnit.SECONDS)
    void aFailedRequestIsSentOnceAndLeftToTheStepsRetry() throws IOException {
        AtomicInteger requests = new AtomicInteger();
        HttpServer ollama = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        ollama.createContext("/api/chat", exchange -> {
            requests.incrementAndGet();
            byte[] body = "{\"error\":\"server busy\"}".getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(503, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        ollama.start();
        try {
            OllamaApi api = OllamaApi.builder()
                    .baseUrl("http://127.0.0.1:" + ollama.getAddress().getPort())
                    .restClientBuilder(RestClient.builder())
                    .build();
            SpringAiLlmService service = (SpringAiLlmService) new OllamaModels(api, ObservationRegistry.NOOP, "30m", false)
                    .build(ModelSettings.of(ModelProvider.OLLAMA, "qwen3:8b"), PricingModel.getALL_YOU_CAN_EAT());

            assertThatExceptionOfType(TransientAiException.class)
                    .isThrownBy(() -> service.getChatModel().call(new Prompt("Reply with the word OK.")));
            assertThat(requests).hasValue(1);
        }
        finally {
            ollama.stop(0);
        }
    }

    @Test
    void aModelThatLeavesThinkUnsetTakesTheProvidersSwitch() {
        assertThat(think(thinking(null), false)).isEqualTo(ThinkOption.ThinkBoolean.DISABLED);
        assertThat(think(thinking(null), null)).as("left to Ollama").isNull();
    }

    @Test
    void aModelsOwnThinkWinsOverTheProviders() {
        assertThat(think(thinking(true), false)).isEqualTo(ThinkOption.ThinkBoolean.ENABLED);
        assertThat(think(thinking(false), true)).isEqualTo(ThinkOption.ThinkBoolean.DISABLED);
    }

    private static ModelSettings thinking(Boolean think) {
        return new ModelSettings(ModelProvider.OLLAMA, "qwen3.6:35b", null, null, null, null, null, null, null, think,
                null, null, null);
    }

    private static ThinkOption think(ModelSettings settings, Boolean provider) {
        return ((OllamaChatOptions) new OllamaModels.Converter(settings, "30m", provider)
                .convertOptions(LlmOptions.withLlmForRole("design.components"), settings.model())).getThinkOption();
    }
}
