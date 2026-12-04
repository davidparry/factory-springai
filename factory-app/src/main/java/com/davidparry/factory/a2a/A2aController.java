package com.davidparry.factory.a2a;

import jakarta.servlet.http.HttpServletRequest;

import org.a2aproject.sdk.jsonrpc.common.json.JsonProcessingException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

/**
 * The A2A endpoints: JSON-RPC at {@code /a2a}, behind the run token as {@code /api/runs} is, and the
 * agent card at {@code /.well-known/agent-card.json}, which any caller may read. The card gives
 * {@code factory.a2a.url} as the server's address, or the address the card was fetched from when
 * that is empty. Every JSON-RPC answer is a 200, an error response included.
 */
@RestController
@ConditionalOnBooleanProperty("factory.a2a.enabled")
class A2aController {

    private final A2aServer server;

    private final String url;

    A2aController(A2aServer server, @Value("${factory.a2a.url:}") String url) {
        this.server = server;
        this.url = url;
    }

    @PostMapping(path = "/a2a", consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    String call(@RequestBody String body, @RequestHeader HttpHeaders headers) {
        return this.server.handle(body, headers);
    }

    @GetMapping(path = "/.well-known/agent-card.json", produces = MediaType.APPLICATION_JSON_VALUE)
    String card(HttpServletRequest request) throws JsonProcessingException {
        String address = this.url.isBlank()
                ? ServletUriComponentsBuilder.fromContextPath(request).path("/a2a").toUriString() : this.url;
        return this.server.card(address);
    }
}
