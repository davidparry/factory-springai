package com.davidparry.factory.domain.design;

import java.io.InputStream;
import java.util.List;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

import com.davidparry.factory.testsupport.JsonFixtures;

import static org.assertj.core.api.Assertions.assertThat;

class DesignGoldenTest {

    @Test
    void eachFixtureIsAcceptedOrRejectedAsItSays() throws Exception {
        for (String resource : List.of("golden/design/cites-ac.json", "golden/design/unknown-id.json")) {
            try (InputStream in = getClass().getClassLoader().getResourceAsStream(resource)) {
                JsonNode node = JsonFixtures.MAPPER.readTree(in);
                ComponentDraft draft = JsonFixtures.MAPPER.treeToValue(node.get("draft"), ComponentDraft.class);
                String requirements = node.path("requirements").asString();

                assertThat(DesignGuard.problem(draft, requirements).isEmpty()).as(node.path("name").asString())
                        .isEqualTo(node.path("accepted").asBoolean());
            }
        }
    }
}
