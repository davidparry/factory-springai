package com.davidparry.factory.adapter.llm;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.client.MockClientHttpRequest;
import org.springframework.mock.http.client.MockClientHttpResponse;

import com.davidparry.factory.testsupport.JsonFixtures;

import static org.assertj.core.api.Assertions.assertThat;

class OllamaNoTruncationTest {

    private final OllamaNoTruncation interceptor = new OllamaNoTruncation(JsonFixtures.MAPPER);

    @Test
    void turnsTruncationOffOnChatRequestsAndFixesTheLength() throws Exception {
        MockClientHttpRequest request = new MockClientHttpRequest(HttpMethod.POST,
                URI.create("http://localhost:11434/api/chat"));
        byte[] body = "{\"model\":\"qwen3:4b-thinking-2507-q4_K_M\",\"messages\":[],\"stream\":false}"
                .getBytes(StandardCharsets.UTF_8);
        request.getHeaders().setContentLength(body.length);
        AtomicReference<byte[]> sent = new AtomicReference<>();

        this.interceptor.intercept(request, body, (req, bytes) -> {
            sent.set(bytes);
            return new MockClientHttpResponse(new byte[0], HttpStatus.OK);
        });

        String json = new String(sent.get(), StandardCharsets.UTF_8);
        assertThat(json).contains("\"truncate\":false").contains("\"model\":\"qwen3:4b-thinking-2507-q4_K_M\"");
        assertThat(request.getHeaders().getContentLength()).isEqualTo(sent.get().length);
    }

    @Test
    void leavesOtherRequestsAlone() throws Exception {
        byte[] body = "{\"model\":\"qwen3:4b-thinking-2507-q4_K_M\",\"messages\":[]}".getBytes(StandardCharsets.UTF_8);

        for (MockClientHttpRequest other : List.of(
                new MockClientHttpRequest(HttpMethod.POST, URI.create("http://localhost:11434/api/show")),
                new MockClientHttpRequest(HttpMethod.GET, URI.create("http://localhost:11434/api/chat")),
                new MockClientHttpRequest(HttpMethod.POST, URI.create("urn:ollama:api/chat")))) {
            AtomicReference<byte[]> sent = new AtomicReference<>();

            this.interceptor.intercept(other, body, (req, bytes) -> {
                sent.set(bytes);
                return new MockClientHttpResponse(new byte[0], HttpStatus.OK);
            });

            assertThat(sent.get()).as(other.getMethod() + " " + other.getURI()).isSameAs(body);
        }
    }

    @Test
    void aChatRequestThatAlreadyChoseKeepsItsBodyAndLength() throws Exception {
        MockClientHttpRequest request = new MockClientHttpRequest(HttpMethod.POST,
                URI.create("http://localhost:11434/api/chat"));
        byte[] chosen = "{\"messages\":[],\"truncate\":true}".getBytes(StandardCharsets.UTF_8);
        AtomicReference<byte[]> sent = new AtomicReference<>();

        this.interceptor.intercept(request, chosen, (req, bytes) -> {
            sent.set(bytes);
            return new MockClientHttpResponse(new byte[0], HttpStatus.OK);
        });

        assertThat(sent.get()).isSameAs(chosen);
        assertThat(request.getHeaders().getContentLength()).isEqualTo(-1);
    }

    @Test
    void leavesBodiesItDoesNotRecogniseAlone() {
        byte[] notJson = "not json".getBytes(StandardCharsets.UTF_8);
        byte[] noMessages = "{\"model\":\"x\"}".getBytes(StandardCharsets.UTF_8);
        byte[] alreadySet = "{\"messages\":[],\"truncate\":true}".getBytes(StandardCharsets.UTF_8);

        assertThat(this.interceptor.amend(notJson)).isSameAs(notJson);
        assertThat(this.interceptor.amend(noMessages)).isSameAs(noMessages);
        assertThat(this.interceptor.amend(alreadySet)).as("an explicit choice is respected").isSameAs(alreadySet);
        assertThat(this.interceptor.amend(new byte[0])).isEmpty();
        assertThat(this.interceptor.amend(null)).isNull();
        byte[] array = "[{\"messages\":[]}]".getBytes(StandardCharsets.UTF_8);
        assertThat(this.interceptor.amend(array)).as("only a chat object is amended").isSameAs(array);
    }
}
