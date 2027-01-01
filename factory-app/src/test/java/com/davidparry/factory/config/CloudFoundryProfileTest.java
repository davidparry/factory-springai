package com.davidparry.factory.config;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;
import org.springframework.boot.Banner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.boot.support.EnvironmentPostProcessorApplicationListener;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.core.env.MutablePropertySources;
import org.springframework.core.env.StandardEnvironment;
import org.springframework.core.env.SystemEnvironmentPropertySource;

import tools.jackson.databind.JsonNode;
import tools.jackson.dataformat.yaml.YAMLMapper;

import com.davidparry.factory.adapter.agent.SpecJar;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

/**
 * The environment Cloud Foundry starts the app in: the jdbc, redis and cloudfoundry profiles, and the
 * service bindings in {@code VCAP_SERVICES}, which Spring Boot reads into {@code vcap.services.*}.
 * Only the environment is built, so nothing connects; BackendBootIT boots the app on it.
 */
class CloudFoundryProfileTest {

    private static final String DB_ROOT_CERT = "-----BEGIN CERTIFICATE-----\nREIgcm9vdA==\n-----END CERTIFICATE-----\n";

    private static final String REDIS_CA = "-----BEGIN CERTIFICATE-----\nUmVkaXMgQ0E=\n-----END CERTIFICATE-----\n";

    /** The variables application.yml reads the model keys and Ollama's address from. */
    private static final Map<String, Object> MODEL_VARIABLES = Map.of("ANTHROPIC_API_KEY", "sk-ant-from-the-environment",
            "OPENAI_API_KEY", "sk-openai-from-the-environment", "OLLAMA_BASE_URL", "http://ollama.from-the-environment:11434");

    /** A cloud binding: user-provided services, with the keys the profile ignores trimmed to a few. */
    private static final String CLOUD_BINDINGS = """
            {
              "user-provided": [{
                "name": "factory-db",
                "label": "user-provided",
                "credentials": {
                  "hostname": "postgres-a1b2c3.cbxyz.eu-central-1.rds.amazonaws.com",
                  "port": "2077",
                  "dbname": "QpXbcLfLsXvT",
                  "username": "f6a3b9c2e1d0",
                  "password": "db-secret",
                  "uri": "postgres://f6a3b9c2e1d0:db-secret@postgres-a1b2c3.cbxyz.eu-central-1.rds.amazonaws.com:2077/QpXbcLfLsXvT",
                  "sslcert": "",
                  "sslrootcert": "-----BEGIN CERTIFICATE-----\\nREIgcm9vdA==\\n-----END CERTIFICATE-----\\n"
                }
              }, {
                "name": "factory-redis",
                "label": "user-provided",
                "credentials": {
                  "hostname": "master.rg-a1b2c3.xyzabc.euc1.cache.amazonaws.com",
                  "port": 1234,
                  "password": "redis-secret",
                  "uri": "rediss://:redis-secret@master.rg-a1b2c3.xyzabc.euc1.cache.amazonaws.com:1234",
                  "cluster_mode": false,
                  "tls": {
                    "host": "master.rg-a1b2c3.xyzabc.euc1.cache.amazonaws.com",
                    "port": 1234,
                    "ca": "-----BEGIN CERTIFICATE-----\\nUmVkaXMgQ0E=\\n-----END CERTIFICATE-----\\n"
                  }
                }
              }, {
                "name": "factory-kafka",
                "label": "user-provided",
                "credentials": {
                  "bootstrap-servers": "pkc-a1b2c.eu-central-1.aws.confluent.cloud:9092",
                  "username": "kafka-key",
                  "password": "kafka-secret"
                }
              }, {
                "name": "factory-llm",
                "label": "user-provided",
                "credentials": {
                  "anthropic-api-key": "sk-ant-from-the-binding",
                  "openai-api-key": "sk-openai-from-the-binding"
                }
              }, {
                "name": "factory-ollama",
                "label": "user-provided",
                "credentials": {
                  "url": "https://ollama.internal.example:11434"
                }
              }, {
                "name": "factory-admin",
                "label": "user-provided",
                "credentials": {
                  "token": "admin-token-from-the-binding",
                  "runs-token": "runs-token-from-the-binding"
                }
              }]
            }
            """;

    @Test
    void cloudBindingsConnectToPostgresRedisAndKafkaOverVerifiedTls() {
        Environment environment = environment(Map.of("VCAP_SERVICES", CLOUD_BINDINGS));

        assertThat(environment.getProperty("spring.datasource.url"))
                .isEqualTo("jdbc:postgresql://postgres-a1b2c3.cbxyz.eu-central-1.rds.amazonaws.com:2077/QpXbcLfLsXvT"
                        + "?sslmode=verify-full");
        assertThat(environment.getProperty("spring.datasource.username")).isEqualTo("f6a3b9c2e1d0");
        assertThat(environment.getProperty("spring.datasource.password")).isEqualTo("db-secret");
        assertThat(environment.getProperty("spring.datasource.hikari.data-source-properties.sslfactory"))
                .isEqualTo("org.postgresql.ssl.SingleCertValidatingFactory");
        assertThat(environment.getProperty("spring.datasource.hikari.data-source-properties.sslfactoryarg"))
                .isEqualTo(DB_ROOT_CERT);

        assertThat(environment.getProperty("spring.data.redis.url"))
                .isEqualTo("rediss://:redis-secret@master.rg-a1b2c3.xyzabc.euc1.cache.amazonaws.com:1234");
        assertThat(environment.getProperty("spring.data.redis.ssl.enabled", Boolean.class)).isTrue();
        assertThat(environment.getProperty("spring.data.redis.ssl.bundle")).isEqualTo("factory-redis");
        assertThat(environment.getProperty("spring.ssl.bundle.pem.factory-redis.truststore.certificate"))
                .isEqualTo(REDIS_CA);

        assertThat(environment.getProperty("spring.kafka.bootstrap-servers"))
                .isEqualTo("pkc-a1b2c.eu-central-1.aws.confluent.cloud:9092");
        assertThat(environment.getProperty("spring.kafka.security.protocol")).isEqualTo("SASL_SSL");
        assertThat(environment.getProperty("spring.kafka.properties.sasl.mechanism")).isEqualTo("PLAIN");
        assertThat(environment.getProperty("spring.kafka.properties.sasl.jaas.config"))
                .isEqualTo("org.apache.kafka.common.security.plain.PlainLoginModule required username=\"kafka-key\" "
                        + "password=\"kafka-secret\";");
    }

    @Test
    void theModelKeysAndTheJudgeComeFromTheirBindingsBeforeTheEnvironment() {
        Map<String, Object> platform = new HashMap<>(MODEL_VARIABLES);
        platform.put("VCAP_SERVICES", CLOUD_BINDINGS);

        Environment environment = environment(platform);

        assertThat(environment.getProperty("spring.ai.anthropic.api-key")).isEqualTo("sk-ant-from-the-binding");
        assertThat(environment.getProperty("spring.ai.openai.api-key")).isEqualTo("sk-openai-from-the-binding");
        assertThat(environment.getProperty("spring.ai.ollama.base-url")).isEqualTo("https://ollama.internal.example:11434");
    }

    @Test
    void theAdminTokenComesFromItsBinding() {
        Environment environment = environment(Map.of("VCAP_SERVICES", CLOUD_BINDINGS));

        assertThat(environment.getProperty("factory.admin.token")).isEqualTo("admin-token-from-the-binding");
        assertThat(environment.getProperty("factory.runs.token")).isEqualTo("runs-token-from-the-binding");
    }

    /** cf set-env factory-springai FACTORY_ADMIN_TOKEN replaces the binding's token at the next restart. */
    @Test
    void factoryAdminTokenInTheEnvironmentBeatsTheBinding() {
        Environment environment = environment(Map.of("VCAP_SERVICES", CLOUD_BINDINGS),
                Map.of("FACTORY_ADMIN_TOKEN", "admin-token-from-the-environment",
                        "FACTORY_RUNS_TOKEN", "runs-token-from-the-environment"));

        assertThat(environment.getProperty("factory.admin.token")).isEqualTo("admin-token-from-the-environment");
        assertThat(environment.getProperty("factory.runs.token")).isEqualTo("runs-token-from-the-environment");
    }

    /** The laptop binds no factory-admin: ops/cloudfoundry/local/run.sh sets the tokens instead. */
    @Test
    void theLaptopsBindingsLeaveTheAdminTokenToTheEnvironment() throws IOException {
        Environment unset = environment(Map.of("VCAP_SERVICES", laptopBindings()));
        Environment set = environment(Map.of("VCAP_SERVICES", laptopBindings()),
                Map.of("FACTORY_ADMIN_TOKEN", "admin-token-from-run-sh",
                        "FACTORY_RUNS_TOKEN", "runs-token-from-run-sh"));

        assertThat(unset.getProperty("factory.admin.token")).isEmpty();
        assertThat(unset.getProperty("factory.runs.token")).isEmpty();
        assertThat(set.getProperty("factory.admin.token")).isEqualTo("admin-token-from-run-sh");
        assertThat(set.getProperty("factory.runs.token")).isEqualTo("runs-token-from-run-sh");
    }

    /** cf push stops on a service the space lacks, and the app on a binding the manifest leaves out. */
    @Test
    void theManifestBindsTheServicesCreateServicesMakesAndTheProfileReads() throws IOException {
        Set<String> bound = new TreeSet<>();
        for (JsonNode service : YAMLMapper.builder().build().readTree(cloudFoundryFile("manifest.yml"))
                .path("applications").path(0).path("services")) {
            bound.add(service.asString());
        }

        assertThat(bound).contains("factory-admin");
        assertThat(names(cloudFoundryFile("create-services.sh"), "(?m)^user_provided (\\S+) "))
                .as("create-services.sh").isEqualTo(bound);
        assertThat(names(Files.readString(Path.of("src", "main", "resources", "application-cloudfoundry.yml")),
                "vcap\\.services\\.([\\w-]+)\\.")).as("application-cloudfoundry.yml").isEqualTo(bound);
    }

    /** SCRAM, and any other mechanism, takes the provider's whole line instead of a username and password. */
    @Test
    void aKafkaBindingWithItsOwnJaasLineKeepsIt() {
        String scram = """
                {"user-provided": [{"name": "factory-kafka", "label": "user-provided", "credentials": {
                  "bootstrap-servers": "kafka-1a2b.aivencloud.com:12345",
                  "sasl-mechanism": "SCRAM-SHA-512",
                  "sasl-jaas-config": "org.apache.kafka.common.security.scram.ScramLoginModule required username=\\"avnadmin\\" password=\\"kafka-secret\\";"
                }}]}
                """;

        Environment environment = environment(Map.of("VCAP_SERVICES", scram));

        assertThat(environment.getProperty("spring.kafka.properties.sasl.mechanism")).isEqualTo("SCRAM-SHA-512");
        assertThat(environment.getProperty("spring.kafka.properties.sasl.jaas.config"))
                .isEqualTo("org.apache.kafka.common.security.scram.ScramLoginModule required username=\"avnadmin\" "
                        + "password=\"kafka-secret\";");
    }

    @Test
    void theLaptopsBindingsReachTheComposeContainersWithoutTls() throws IOException {
        Environment environment = environment(Map.of("VCAP_SERVICES", laptopBindings()));

        assertThat(environment.getProperty("spring.datasource.url"))
                .isEqualTo("jdbc:postgresql://localhost:5432/factory?sslmode=disable");
        assertThat(environment.getProperty("spring.datasource.username")).isEqualTo("factory");
        assertThat(environment.getProperty("spring.datasource.password")).isEqualTo("factory");
        assertThat(environment.getProperty("spring.data.redis.url")).isEqualTo("redis://localhost:6379");
        assertThat(environment.getProperty("spring.data.redis.ssl.enabled", Boolean.class)).isFalse();
        assertThat(environment.getProperty("spring.kafka.bootstrap-servers")).isEqualTo("localhost:9092");
        assertThat(environment.getProperty("spring.kafka.security.protocol")).isEqualTo("PLAINTEXT");
    }

    @Test
    void withoutModelBindingsTheKeysAndTheJudgeComeFromTheEnvironment() throws IOException {
        Map<String, Object> platform = new HashMap<>(MODEL_VARIABLES);
        platform.put("VCAP_SERVICES", laptopBindings());

        Environment environment = environment(platform);

        assertThat(environment.getProperty("spring.ai.anthropic.api-key")).isEqualTo("sk-ant-from-the-environment");
        assertThat(environment.getProperty("spring.ai.openai.api-key")).isEqualTo("sk-openai-from-the-environment");
        assertThat(environment.getProperty("spring.ai.ollama.base-url")).isEqualTo("http://ollama.from-the-environment:11434");
    }

    @Test
    void withNeitherTheKeysStayUnsetAndTheJudgeIsOnThisMachine() throws IOException {
        Environment environment = environment(Map.of("VCAP_SERVICES", laptopBindings()));

        assertThat(environment.getProperty("spring.ai.anthropic.api-key")).isEqualTo("not-set");
        assertThat(environment.getProperty("spring.ai.openai.api-key")).isEqualTo("not-set");
        assertThat(environment.getProperty("spring.ai.ollama.base-url")).isEqualTo("http://localhost:11434");
    }

    /** The deploy builds leave the in-JVM judge out with -Dwithout-modeljars. */
    @Test
    void theJudgeStaysOnOllama() {
        Environment environment = environment(Map.of("VCAP_SERVICES", CLOUD_BINDINGS));

        assertThat(environment.getProperty("factory.models.decision.provider")).isEqualTo("ollama");
        assertThat(environment.getProperty("factory.models.decision.model")).isEqualTo("qwen3:8b-q4_K_M");
        assertThat(environment.getProperty("factory.models.decision.think")).isEqualTo("true");
        assertThat(environment.getProperty("factory.models.decision.max-tokens", Integer.class)).isEqualTo(2048);
        assertThat(environment.getProperty("factory.screen.backend")).as("its model is in the module left out too")
                .isEqualTo("phrases");
    }

    /** The catalog step thinks on the judge, so it gets a longer reply and a window twice as much wider. */
    @Test
    void theCatalogStepRepliesAtLengthAsTheOllamaJudgeProfileHasIt() {
        Map<String, Environment> environments = Map.of("cloudfoundry",
                environment(Map.of("VCAP_SERVICES", CLOUD_BINDINGS)), "ollama-judge",
                environment(Map.of(), Map.of(), "ollama-judge"));

        environments.forEach((profile, environment) -> {
            assertThat(environment.getProperty("factory.models.agents.[requirements.catalog].max-tokens",
                    Integer.class)).as(profile).isEqualTo(4096);
            assertThat(environment.getProperty("factory.models.agents.[requirements.catalog].num-ctx",
                    Integer.class)).as(profile).isEqualTo(20480);
        });
    }

    /** The test setup step calls the spec server's tools on the judge, so it gets the catalog's window. */
    @Test
    void theTestSetupStepGetsTheCatalogsWindowAsTheOllamaJudgeProfileHasIt() {
        Map<String, Environment> environments = Map.of("cloudfoundry",
                environment(Map.of("VCAP_SERVICES", CLOUD_BINDINGS)), "ollama-judge",
                environment(Map.of(), Map.of(), "ollama-judge"));

        environments.forEach((profile, environment) -> {
            assertThat(environment.getProperty("factory.models.agents.[tests.setup].num-ctx", Integer.class))
                    .as(profile).isEqualTo(20480);
            assertThat(environment.getProperty("factory.models.agents.[tests.setup].max-tokens")).as(profile)
                    .isNull();
        });
    }

    @Test
    void validateChangeGetsADoubledContextWindowWithoutChangingTheJudgeDefaults() {
        Environment cloud = environment(Map.of("VCAP_SERVICES", CLOUD_BINDINGS));
        Environment ollama = environment(Map.of(), Map.of(), "ollama-judge");
        String context = "factory.models.agents.[development.validate].num-ctx";

        assertThat(cloud.getProperty(context, Integer.class)).isEqualTo(32768);
        assertThat(ollama.getProperty(context, Integer.class)).isEqualTo(40960);
        for (Environment environment : List.of(cloud, ollama)) {
            assertThat(environment.getProperty("factory.models.agents.[development.validate].max-tokens")).isNull();
            assertThat(environment.getProperty("factory.models.decision.num-ctx")).isNull();
            assertThat(environment.getProperty("factory.models.decision.max-tokens", Integer.class)).isEqualTo(2048);
        }
    }

    @Test
    void theCanaryChecksTheModelsEverywhereButOnTheLocalProfile() throws IOException {
        Environment cloud = environment(Map.of("VCAP_SERVICES", CLOUD_BINDINGS));
        Environment local = environment(Map.of("VCAP_SERVICES", laptopBindings()), Map.of(), "local");

        assertThat(cloud.getProperty("factory.canary.enabled", Boolean.class)).isTrue();
        assertThat(local.getProperty("factory.canary.enabled", Boolean.class)).isFalse();
    }

    @Test
    void everyPartThatHoldsStateIsSharedByTheInstances() {
        Environment environment = environment(Map.of("VCAP_SERVICES", CLOUD_BINDINGS));

        assertThat(environment.getProperty("factory.memory.backend")).isEqualTo("jdbc");
        assertThat(environment.getProperty("factory.memory.board.backend")).isEqualTo("redis");
        assertThat(environment.getProperty("factory.memory.context.backend")).isEqualTo("redis");
        assertThat(environment.getProperty("factory.memory.locks.backend")).isEqualTo("redis");
        assertThat(environment.getProperty("factory.spend.backend")).isEqualTo("redis");
        assertThat(environment.getProperty("factory.messages.backend")).isEqualTo("kafka");
    }

    @Test
    void cloudFoundryChecksTheAppOnItsPortAndStopsItWithinTenSeconds() {
        Environment environment = environment(Map.of("VCAP_SERVICES", CLOUD_BINDINGS, "PORT", "61001"));

        assertThat(environment.getProperty("server.port")).isEqualTo("61001");
        assertThat(environment.getProperty("management.endpoint.health.probes.enabled", Boolean.class)).isTrue();
        assertThat(environment.getProperty("management.endpoint.health.group.readiness.include"))
                .isEqualTo("readinessState,db,redis");
        assertThat(environment.getProperty("spring.lifecycle.timeout-per-shutdown-phase")).isEqualTo("8s");
        assertThat(environment.getProperty("logging.structured.format.console")).isEqualTo("ecs");
    }

    @Test
    void aRequestsLinkOpensThePagesPublicRouteOrTheLaptopsPage() throws IOException {
        Environment cloud = environment(Map.of("VCAP_SERVICES", CLOUD_BINDINGS, "FACTORY_HITL_LINK_BASE",
                "https://factory-hitl-staging.apps.example.com/r"));
        Environment laptop = environment(Map.of("VCAP_SERVICES", laptopBindings()));

        assertThat(cloud.getProperty("factory.hitl.link-base")).isEqualTo("https://factory-hitl-staging.apps.example.com/r");
        assertThat(laptop.getProperty("factory.hitl.link-base")).isEqualTo("http://localhost:5174/r");
    }

    @Test
    void aMissingBindingFailsNamingTheValueItLacks() {
        Environment environment = environment(Map.of("VCAP_SERVICES", "{}"));

        Throwable failure = catchThrowable(() -> environment.getProperty("spring.datasource.url"));

        assertThat(failure).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("vcap.services.factory-db.credentials.hostname");
    }

    @Test
    void theLaptopAndCloudFoundryStartTheSpecServerTheJarCarriesWithNoSettings() throws IOException {
        List<Environment> environments = List.of(environment(Map.of("VCAP_SERVICES", CLOUD_BINDINGS)),
                environment(Map.of("VCAP_SERVICES", laptopBindings())));

        for (Environment environment : environments) {
            SpecProperties spec = Binder.get(environment).bind("factory.spec", SpecProperties.class).get();
            assertThat(spec.jar()).isEqualTo(SpecJar.BUNDLED);
            assertThat(spec.idle()).isEqualTo(Duration.ofMinutes(10));
            assertThat(environment.getProperty("spring.ai.mcp.client.stdio.connections.spec.command")).isNull();
        }
        assertThat(Files.readString(Path.of("..", "ops", "cloudfoundry", "local", "run.sh"))).doesNotContain("SPEC_MCP");
        assertThat(Files.readString(Path.of("..", "ops", "local", "run.sh"))).doesNotContain("SPEC_MCP");
        assertThat(cloudFoundryFile("manifest.yml")).doesNotContain("SPEC_MCP")
                .contains("memory_calculator: { headroom: 20 }");
    }

    /** The buildpack ships a JRE with no build tool, so there a person confirms the tests the unit step wrote. */
    @Test
    void cloudFoundryRunsNoTestsAndAnyOtherProfileRunsThemForFourMinutes() throws IOException {
        TestRunProperties cloud = Binder.get(environment(Map.of("VCAP_SERVICES", CLOUD_BINDINGS)))
                .bind("factory.tests.run", TestRunProperties.class).get();
        TestRunProperties local = Binder.get(environment(Map.of("VCAP_SERVICES", laptopBindings()), Map.of(), "local"))
                .bind("factory.tests.run", TestRunProperties.class).get();

        assertThat(cloud).isEqualTo(new TestRunProperties(false, Duration.ofMinutes(4), "docker"));
        assertThat(local).isEqualTo(new TestRunProperties(true, Duration.ofMinutes(4), "docker"));
    }

    @Test
    void theGitMcpProfilePointsAtTheLocalServerAndTheLaptopDoesNotStartIt() throws IOException {
        Environment off = environment(Map.of("VCAP_SERVICES", laptopBindings()));
        Environment on = environment(Map.of("VCAP_SERVICES", laptopBindings()),
                Map.of("GIT_MCP_COMMAND", "/usr/bin/java", "GIT_MCP_JAR", "/work/factory-git-mcp.jar"),
                "jdbc,redis,cloudfoundry,git-mcp");
        String script = Files.readString(Path.of("..", "ops", "cloudfoundry", "local", "run.sh"));

        assertThat(off.getProperty("spring.ai.mcp.client.stdio.connections.git.command")).isNull();
        assertThat(on.getProperty("spring.ai.mcp.client.stdio.connections.git.command")).isEqualTo("/usr/bin/java");
        assertThat(on.getProperty("spring.ai.mcp.client.stdio.connections.git.args[0]")).isEqualTo("-jar");
        assertThat(on.getProperty("spring.ai.mcp.client.stdio.connections.git.args[1]"))
                .isEqualTo("/work/factory-git-mcp.jar");
        assertThat(on.getProperty("spring.ai.mcp.client.request-timeout")).isEqualTo("120s");
        assertThat(on.getProperty("spring.ai.mcp.client.stdio.connections.git.env.GIT_MCP_ROOT"))
                .isEqualTo("target/agent-sandbox");
        assertThat(script).doesNotContain("git-mcp");
        String local = Files.readString(Path.of("..", "ops", "local", "run.sh"));
        assertThat(local).contains("git-mcp").contains("FACTORY_SANDBOX_ROOT").contains("GIT_MCP_JAR");
    }

    @Test
    void theClientMcpProfilePointsAtTheLocalServerAndTheCloudScriptDoesNotStartIt() throws IOException {
        Environment on = environment(Map.of("VCAP_SERVICES", laptopBindings()),
                Map.of("CLIENT_MCP_COMMAND", "/usr/bin/java", "CLIENT_MCP_JAR", "/work/factory-client-mcp.jar"),
                "jdbc,redis,cloudfoundry,client-mcp");
        String cloud = Files.readString(Path.of("..", "ops", "cloudfoundry", "local", "run.sh"));
        String local = Files.readString(Path.of("..", "ops", "local", "run.sh"));

        assertThat(on.getProperty("spring.ai.mcp.client.stdio.connections.client.command")).isEqualTo("/usr/bin/java");
        assertThat(on.getProperty("spring.ai.mcp.client.stdio.connections.client.args[0]")).isEqualTo("-jar");
        assertThat(on.getProperty("spring.ai.mcp.client.stdio.connections.client.args[1]"))
                .isEqualTo("/work/factory-client-mcp.jar");
        assertThat(cloud).doesNotContain("client-mcp").doesNotContain("CLIENT_MCP_JAR");
        assertThat(local).contains("client-mcp").contains("CLIENT_MCP_JAR");
    }

    /** The file ops/cloudfoundry/local/run.sh starts the app with, beside the containers its compose file runs. */
    private static String laptopBindings() throws IOException {
        return Files.readString(Path.of("..", "ops", "cloudfoundry", "local", "vcap-services.json"));
    }

    private static String cloudFoundryFile(String name) throws IOException {
        return Files.readString(Path.of("..", "ops", "cloudfoundry", name));
    }

    private static Set<String> names(String text, String pattern) {
        return Pattern.compile(pattern).matcher(text).results().map(match -> match.group(1))
                .collect(Collectors.toCollection(TreeSet::new));
    }

    private static Environment environment(Map<String, Object> platform) {
        return environment(platform, Map.of());
    }

    /**
     * The environment the profiles resolve in, where {@code platform} stands in for the variables Cloud
     * Foundry sets, and {@code variables} for the process's own, such as one set with cf set-env, which
     * beat the profile files. This machine's own variables and system properties are left out, so a
     * {@code SPRING_AI_ANTHROPIC_API_KEY} in the shell running the build cannot change the outcome.
     */
    private static Environment environment(Map<String, Object> platform, Map<String, Object> variables) {
        return environment(platform, variables, "jdbc,redis,cloudfoundry");
    }

    private static Environment environment(Map<String, Object> platform, Map<String, Object> variables,
            String profiles) {
        SpringApplication app = new SpringApplication(NoBeans.class);
        app.setWebApplicationType(WebApplicationType.NONE);
        app.setBannerMode(Banner.Mode.OFF);
        app.setLogStartupInfo(false);
        StandardEnvironment environment = new StandardEnvironment() {
            @Override
            protected void customizePropertySources(MutablePropertySources propertySources) {
            }
        };
        environment.getPropertySources().addLast(new SystemEnvironmentPropertySource(
                StandardEnvironment.SYSTEM_ENVIRONMENT_PROPERTY_SOURCE_NAME, variables));
        app.setEnvironment(environment);
        // Only the listener that reads VCAP_SERVICES and the profile files, so logging is left as it is.
        app.setListeners(List.of(new EnvironmentPostProcessorApplicationListener()));
        Map<String, Object> properties = new HashMap<>(platform);
        properties.put("spring.profiles.active", profiles);
        // Only the application's own files: the tests' config/application.yml would put the judge on Ollama anyway.
        properties.put("spring.config.location", "classpath:/");
        app.setDefaultProperties(properties);
        try (ConfigurableApplicationContext context = app.run()) {
            return context.getEnvironment();
        }
    }

    @Configuration(proxyBeanMethods = false)
    static class NoBeans {
    }
}
