package com.davidparry.factory.config;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.core.io.DefaultResourceLoader;

import com.davidparry.factory.adapter.archive.ObjectStore;
import com.davidparry.factory.adapter.pass.AgentPack;
import com.davidparry.factory.adapter.pass.AgentPacks;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.ModelRole;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.run.RunArchive;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

class CloudConfigTest {

    private final CloudConfig config = new CloudConfig();

    @Test
    void aStoredArchiveKeepsRunsInTheConfiguredBucket() {
        Map<String, String> stored = new HashMap<>();
        ObjectStore objects = new ObjectStore() {
            @Override
            public void put(String bucket, String key, String body) {
                stored.put(bucket + "/" + key, body);
            }

            @Override
            public Optional<String> get(String bucket, String key) {
                return Optional.ofNullable(stored.get(bucket + "/" + key));
            }
        };
        CloudProperties properties = new CloudProperties();
        properties.getArchive().setBucket("runs-eu");

        RunArchive archive = this.config.objectArchive(objects, properties);
        archive.store(new WorkId("work-1"), "{\"verdict\":\"ready\"}");

        assertThat(stored).containsOnlyKeys("runs-eu/work-1");
        assertThat(archive.read(new WorkId("work-1"))).contains("{\"verdict\":\"ready\"}");
    }

    @Test
    void aStoredSecretSourceReadsThroughTheBackendsReader() {
        assertThat(this.config.storedSecrets(name -> "value-of-" + name).resolve("factory-model-key"))
                .isEqualTo("value-of-factory-model-key");
    }

    @Test
    void thePhraseScreenKeepsTheReadinessScopeOrAStandInAndEveryOtherNeedsIt() {
        List<AgentPack> packs = AgentPacks.load(new DefaultResourceLoader()).all();
        AgentPack unscoped = new AgentPack(AgentId.READINESS, ModelRole.DECISION, null, null, null, null, null,
                "agents/readiness/", false);
        AgentPack other = new AgentPack(AgentId.TRACEABILITY, ModelRole.DECISION, "traceability reports", null, null,
                null, null, "agents/traceability/", false);

        assertThat(CloudConfig.scope(packs)).startsWith("software requirements");
        assertThat(CloudConfig.firstReaderScope(packs)).isEqualTo(CloudConfig.scope(packs));
        assertThat(CloudConfig.scope(List.of(other))).isEqualTo("requirements for the software the factory builds");
        assertThatIllegalStateException().isThrownBy(() -> CloudConfig.firstReaderScope(List.of(unscoped, other)))
                .withMessageContaining("needs its scope")
                .withMessageContaining("factory.screen.backend=phrases");
        assertThatIllegalStateException().isThrownBy(() -> CloudConfig.firstReaderScope(List.of(other)))
                .withMessageContaining("'readiness', which is missing");
    }

    @Test
    void aLocalFactoryKeepsItsIntakeNoticesArchiveAndSecretsInThisProcess() {
        RunArchive archive = this.config.localArchive();
        archive.store(new WorkId("work-1"), "{}");

        assertThat(archive.read(new WorkId("work-1"))).as("the blackboard is the record of a local run").isEmpty();
        assertThat(this.config.localIntake().poll(10)).isEmpty();
        assertThat(this.config.localSecrets().resolve("PATH")).isEqualTo(System.getenv("PATH"));
    }
}
