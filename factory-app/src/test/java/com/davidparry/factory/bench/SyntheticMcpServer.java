package com.davidparry.factory.bench;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import org.apache.catalina.Context;
import org.apache.catalina.LifecycleException;
import org.apache.catalina.Wrapper;
import org.apache.catalina.startup.Tomcat;

import io.modelcontextprotocol.server.McpServer;
import io.modelcontextprotocol.server.McpServerFeatures.SyncToolSpecification;
import io.modelcontextprotocol.server.McpSyncServer;
import io.modelcontextprotocol.server.transport.HttpServletStreamableServerTransportProvider;
import io.modelcontextprotocol.spec.McpSchema.CallToolRequest;
import io.modelcontextprotocol.spec.McpSchema.CallToolResult;
import io.modelcontextprotocol.spec.McpSchema.ServerCapabilities;
import io.modelcontextprotocol.spec.McpSchema.Tool;

/**
 * An MCP server in the test JVM, on the streamable HTTP transport in an embedded Tomcat on a free
 * port, that offers the agents a product glossary. Each case gives it the answers it holds, and it
 * records every call with its arguments and {@code _meta}, which the bench checks carries the
 * running agent and nothing more.
 */
public final class SyntheticMcpServer implements AutoCloseable {

    /** The path the transport serves. */
    public static final String ENDPOINT = "/mcp";

    /** The glossary tool, by the name the model calls. */
    public static final String LOOKUP_TERM = "lookupTerm";

    /** Every tool the server offers. */
    public static final Set<String> TOOLS = Set.of(LOOKUP_TERM);

    private static SyntheticMcpServer shared;

    private final Tomcat tomcat;

    private final McpSyncServer server;

    private final int port;

    private Map<String, Map<String, String>> fixture = Map.of();

    private final List<Call> calls = new ArrayList<>();

    private SyntheticMcpServer() {
        HttpServletStreamableServerTransportProvider transport = HttpServletStreamableServerTransportProvider.builder()
                .mcpEndpoint(ENDPOINT).build();
        this.server = McpServer.sync(transport).serverInfo("synthetic-glossary", "1.0")
                .capabilities(ServerCapabilities.builder().tools(true).build()).tools(lookupTerm()).build();
        this.tomcat = new Tomcat();
        try {
            this.tomcat.setBaseDir(Files.createTempDirectory("synthetic-mcp").toString());
        }
        catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
        this.tomcat.setPort(0);
        Context context = this.tomcat.addContext("", null);
        Wrapper servlet = Tomcat.addServlet(context, "mcp", transport);
        servlet.setAsyncSupported(true);
        context.addServletMappingDecoded(ENDPOINT, "mcp");
        try {
            this.tomcat.start();
        }
        catch (LifecycleException ex) {
            throw new IllegalStateException("The synthetic MCP server did not start", ex);
        }
        this.port = this.tomcat.getConnector().getLocalPort();
    }

    /** A server of its own, which the caller closes. */
    public static SyntheticMcpServer start() {
        return new SyntheticMcpServer();
    }

    /** The JVM's one server, started on first use and kept for every context that names its URL. */
    public static synchronized SyntheticMcpServer shared() {
        if (shared == null) {
            shared = new SyntheticMcpServer();
        }
        return shared;
    }

    /** The base URL a client joins {@link #ENDPOINT} to. */
    public String url() {
        return "http://localhost:" + this.port;
    }

    /** Answers from {@code answers} from now on, per tool and argument, and forgets the calls made so far. */
    public synchronized void use(Map<String, Map<String, String>> answers) {
        Map<String, Map<String, String>> copy = new LinkedHashMap<>();
        answers.forEach((tool, byArgument) -> copy.put(tool, Map.copyOf(byArgument)));
        this.fixture = Map.copyOf(copy);
        this.calls.clear();
    }

    /** The calls made since {@link #use}, oldest first. */
    public synchronized List<Call> calls() {
        return List.copyOf(this.calls);
    }

    @Override
    public void close() {
        this.server.closeGracefully();
        try {
            this.tomcat.stop();
            this.tomcat.destroy();
        }
        catch (LifecycleException ex) {
            throw new IllegalStateException("The synthetic MCP server did not stop", ex);
        }
    }

    private SyncToolSpecification lookupTerm() {
        Map<String, Object> schema = Map.of("type", "object", "properties",
                Map.of("term", Map.of("type", "string", "description", "The word or phrase, for example retention period")),
                "required", List.of("term"));
        return SyncToolSpecification.builder()
                .tool(Tool.builder(LOOKUP_TERM, schema).description(
                        "Look up a term in this product's glossary: what the business means by it and any value it is set to.")
                        .build())
                .callHandler((exchange, request) -> answer(request)).build();
    }

    private synchronized CallToolResult answer(CallToolRequest request) {
        Map<String, Object> arguments = request.arguments() == null ? Map.of() : request.arguments();
        Object asked = arguments.get("term");
        String term = asked == null ? "" : asked.toString();
        String found = find(this.fixture.getOrDefault(request.name(), Map.of()), term);
        String answer = found != null ? found : "The glossary has no entry for '" + term + "'.";
        this.calls.add(new Call(request.name(), arguments, request.meta() == null ? Map.of() : request.meta(), answer));
        return CallToolResult.builder().addTextContent(answer).isError(false).build();
    }

    private static String find(Map<String, String> answers, String term) {
        String asked = normal(term);
        for (Map.Entry<String, String> entry : answers.entrySet()) {
            String key = normal(entry.getKey());
            if (!asked.isEmpty() && (asked.equals(key) || asked.contains(key) || key.contains(asked))) {
                return entry.getValue();
            }
        }
        return null;
    }

    private static String normal(String text) {
        return text.strip().toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
    }

    /** One tool call: the tool, the arguments and {@code _meta} it was sent, and the answer it gave. */
    public record Call(String tool, Map<String, Object> arguments, Map<String, Object> meta, String answer) {

        public Call {
            arguments = Collections.unmodifiableMap(new LinkedHashMap<>(arguments));
            meta = Collections.unmodifiableMap(new LinkedHashMap<>(meta));
        }
    }
}
