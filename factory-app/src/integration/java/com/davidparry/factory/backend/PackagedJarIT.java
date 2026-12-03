package com.davidparry.factory.backend;

import java.io.IOException;
import java.net.ConnectException;
import java.net.ServerSocket;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

/**
 * The jar this build packaged, started in a JVM of its own on nothing but what the jar holds. Every
 * other test runs on the test classpath, which has every module and all they depend on, so a class
 * the jar leaves out fails here and nowhere else, as one can when a build leaves a module out: CI
 * runs this test on the Cloud Foundry jar too. The factory builds the service of every model the
 * configuration names at startup, through each provider's own client, and registers it with Embabel,
 * which lists them; so a jar that starts has a service for every model it names. The providers point
 * at a port nothing listens on, so no call leaves the machine.
 */
@Timeout(value = 2, unit = TimeUnit.MINUTES)
class PackagedJarIT {

    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();

    /** The models the local and ollama-judge profiles name: design's, its fallback and the judge. */
    private static final List<String> MODELS = List.of("claude-sonnet-5-5", "qwen3.6:35b-a3b-coding-mtp-q4_K_M",
            "qwen3:8b-q4_K_M");

    @TempDir
    Path work;

    @Test
    void thePackagedJarStartsWithAServiceForEveryModelItNames() throws Exception {
        int port = freePort();
        String nowhere = "http://127.0.0.1:" + freePort();
        Path log = this.work.resolve("app.log");
        ProcessBuilder builder = new ProcessBuilder(Path.of(System.getProperty("java.home"), "bin", "java").toString(),
                "-jar", packagedJar().toString(), "--spring.profiles.active=local,ollama-judge",
                "--server.port=" + port, "--spring.ai.anthropic.base-url=" + nowhere,
                "--spring.ai.openai.base-url=" + nowhere + "/v1", "--spring.ai.ollama.base-url=" + nowhere)
            .directory(this.work.toFile())
            .redirectErrorStream(true)
            .redirectOutput(log.toFile());
        builder.environment()
            .keySet()
            .removeIf((name) -> name.endsWith("_API_KEY") || name.startsWith("SPRING_") || name.startsWith("VCAP_"));
        Process app = builder.start();
        try {
            await().atMost(Duration.ofSeconds(90))
                .pollInterval(Duration.ofMillis(500))
                .failFast(() -> assertThat(app.isAlive())
                    .as(() -> "The packaged jar stopped with exit code " + app.exitValue()
                            + "; it logged, stack frames left out:\n" + logged(log))
                    .isTrue())
                .untilAsserted(() -> health(port), (health) -> {
                    assertThat(health).as("an answer from the health check").isNotNull();
                    assertThat(health.statusCode())
                        .as(() -> "the health check's status; the app logged, stack frames left out:\n" + logged(log))
                        .isEqualTo(200);
                    JsonNode check = JsonMapper.shared().readTree(health.body());
                    assertThat(check.path("status").asString()).isEqualTo("UP");
                });
            String started = Files.readString(log);
            assertThat(started).as("Embabel lists the models it registered").contains("Available LLMs:");
            MODELS.forEach((model) -> assertThat(started).as("the service for %s", model)
                .contains("name: " + model + ", provider: "));
        }
        finally {
            app.destroy();
            if (!app.waitFor(30, TimeUnit.SECONDS)) {
                app.destroyForcibly();
            }
        }
    }

    /** The health check's answer, or null while the app is not listening yet. */
    private static HttpResponse<String> health(int port) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/actuator/health"))
            .timeout(Duration.ofSeconds(60))
            .build();
        try {
            return HTTP.send(request, HttpResponse.BodyHandlers.ofString());
        }
        catch (ConnectException notListeningYet) {
            return null;
        }
    }

    private static Path packagedJar() throws IOException {
        Path target = Path.of(System.getProperty("basedir", "."), "target");
        List<Path> jars = new ArrayList<>();
        try (DirectoryStream<Path> found = Files.newDirectoryStream(target, "factory-app-*.jar")) {
            found.forEach(jars::add);
        }
        assertThat(jars).as("the jar the package phase wrote to %s", target).hasSize(1);
        return jars.getFirst();
    }

    private static int freePort() throws IOException {
        try (ServerSocket socket = new ServerSocket(0)) {
            return socket.getLocalPort();
        }
    }

    private static String logged(Path log) {
        try (Stream<String> lines = Files.lines(log)) {
            List<String> told = lines.filter((line) -> !line.stripLeading().startsWith("at ")
                    && !line.stripLeading().startsWith("...")).toList();
            return String.join("\n", told.subList(Math.max(0, told.size() - 40), told.size()));
        }
        catch (IOException ex) {
            return "(its log could not be read: " + ex.getMessage() + ")";
        }
    }

}
