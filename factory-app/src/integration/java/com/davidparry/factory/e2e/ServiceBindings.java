package com.davidparry.factory.e2e;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.util.List;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

import com.davidparry.factory.testsupport.JsonFixtures;

/**
 * Cloud Foundry's service bindings for the cloudfoundry stack: the laptop's, from
 * {@code ops/cloudfoundry/local}, pointed at the stack's containers, and the manifest's
 * {@code factory-admin}, which the laptop leaves to run.sh's FACTORY_ADMIN_TOKEN. Cloud Foundry
 * hands them to the application in {@code VCAP_SERVICES}, beside {@code VCAP_APPLICATION}, and
 * Spring Boot reads both while it prepares the environment, before any test property exists, so
 * they go in as system properties before the context starts.
 */
final class ServiceBindings {

    private static final String LAPTOP_BINDINGS = "ops/cloudfoundry/local/vcap-services.json";

    private static final List<String> VARIABLES = List.of("VCAP_APPLICATION", "VCAP_SERVICES");

    private ServiceBindings() {
    }

    static void bind() {
        System.setProperty("VCAP_APPLICATION", "{\"application_name\": \"factory-springai\", \"space_name\": \"e2e\"}");
        System.setProperty("VCAP_SERVICES", services());
    }

    static void unbind() {
        VARIABLES.forEach(System::clearProperty);
    }

    private static String services() {
        JsonNode bindings;
        try {
            bindings = JsonFixtures.MAPPER.readTree(Files.readString(RepositoryFiles.find(LAPTOP_BINDINGS)));
        }
        catch (IOException ex) {
            throw new UncheckedIOException("Could not read " + LAPTOP_BINDINGS, ex);
        }
        ObjectNode database = credentials(bindings, "factory-db");
        database.put("hostname", StackContainers.POSTGRES.getHost());
        database.put("port", String.valueOf(StackContainers.POSTGRES.getFirstMappedPort()));
        database.put("dbname", StackContainers.POSTGRES.getDatabaseName());
        database.put("username", StackContainers.POSTGRES.getUsername());
        database.put("password", StackContainers.POSTGRES.getPassword());
        credentials(bindings, "factory-redis").put("uri", StackContainers.redis());
        credentials(bindings, "factory-kafka").put("bootstrap-servers", StackContainers.KAFKA.getBootstrapServers());
        ((ArrayNode) bindings.get("user-provided")).addObject()
                .put("name", "factory-admin")
                .put("label", "user-provided")
                .putObject("credentials")
                .put("token", "test-admin-token")
                .put("runs-token", "test-runs-token");
        return JsonFixtures.MAPPER.writeValueAsString(bindings);
    }

    private static ObjectNode credentials(JsonNode bindings, String name) {
        for (JsonNode group : bindings) {
            for (JsonNode binding : group) {
                if (name.equals(binding.path("name").asString())) {
                    return (ObjectNode) binding.get("credentials");
                }
            }
        }
        throw new IllegalStateException(LAPTOP_BINDINGS + " binds no " + name);
    }
}
