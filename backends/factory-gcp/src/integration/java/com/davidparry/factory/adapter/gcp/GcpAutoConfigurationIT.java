package com.davidparry.factory.adapter.gcp;

import java.util.List;
import java.util.stream.Stream;

import com.google.auth.Credentials;
import com.google.auth.oauth2.AccessToken;
import com.google.auth.oauth2.GoogleCredentials;
import io.floci.testcontainers.gcp.FlociGcpContainer;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import com.davidparry.factory.adapter.archive.ObjectRunArchive;
import com.davidparry.factory.adapter.archive.ObjectStore;
import com.davidparry.factory.adapter.llm.SpendStore;
import com.davidparry.factory.adapter.messages.IntakeCodec;
import com.davidparry.factory.adapter.messages.MessageQueue;
import com.davidparry.factory.adapter.messages.MessageTopic;
import com.davidparry.factory.adapter.messages.QueueRunIntake;
import com.davidparry.factory.adapter.secrets.SecretReader;
import com.davidparry.factory.config.CloudProperties;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.run.IntakeMessage;
import com.davidparry.factory.domain.run.RunArchive;
import com.davidparry.factory.domain.run.RunIntake;
import com.davidparry.factory.testsupport.JsonFixtures;
import com.davidparry.factory.testsupport.TestImages;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * {@link GcpAutoConfiguration} on floci-gcp: each component whose backend is {@code gcp} or
 * {@code firestore} gets its GCP port, built from {@code factory.gcp}, and no other component does.
 */
@Testcontainers
class GcpAutoConfigurationIT {

    @Container
    static final FlociGcpContainer FLOCI = new FlociGcpContainer(TestImages.FLOCI_GCP);

    private final ApplicationContextRunner contexts = new ApplicationContextRunner()
            .withUserConfiguration(CloudNames.class)
            .withConfiguration(AutoConfigurations.of(GcpAutoConfiguration.class));

    @Test
    void gcpAndFirestorePutEachComponentOnItsGcpPort() {
        this.contexts.withPropertyValues(onFloci("factory.cloud=gcp", "factory.spend.backend=firestore",
                "factory.messages.queue=factory-runs-config", "factory.archive.bucket=factory-runs-config"))
                .run(context -> {
                    assertThat(context.getBean(MessageQueue.class)).isInstanceOf(PubSubMessageQueue.class);
                    assertThat(context.getBean(MessageTopic.class)).isInstanceOf(PubSubMessageTopic.class);
                    assertThat(context.getBean(ObjectStore.class)).isInstanceOf(GcsObjectStore.class);
                    assertThat(context.getBean(SecretReader.class)).isInstanceOf(GcpSecretReader.class);
                    assertThat(context.getBean(SpendStore.class)).isInstanceOf(FirestoreSpendStore.class);

                    WorkId work = new WorkId("gcp-config");
                    RunIntake intake = new QueueRunIntake(context.getBean(MessageQueue.class),
                            new IntakeCodec(JsonFixtures.MAPPER));
                    intake.send(new IntakeMessage(work, IntakeMessage.Kind.START, "Must charge in EUR.", List.of()));
                    assertThat(intake.poll(1)).singleElement().extracting(IntakeMessage::work).isEqualTo(work);
                    RunArchive archive = new ObjectRunArchive(context.getBean(ObjectStore.class), "factory-runs-config");
                    archive.store(work, "requirements\n");
                    assertThat(archive.read(work)).contains("requirements\n");
                });
    }

    @Test
    void eachComponentChoosesGcpOnItsOwn() {
        this.contexts.withPropertyValues(onFloci("factory.archive.backend=gcp")).run(context -> assertThat(context)
                .hasSingleBean(GcpHttp.class)
                .hasSingleBean(ObjectStore.class)
                .doesNotHaveBean(MessageQueue.class)
                .doesNotHaveBean(SecretReader.class)
                .doesNotHaveBean(SpendStore.class));
        this.contexts.withPropertyValues(onFloci("factory.spend.backend=firestore")).run(context -> assertThat(context)
                .hasSingleBean(SpendStore.class)
                .doesNotHaveBean(GcpHttp.class)
                .doesNotHaveBean(ObjectStore.class));
    }

    @Test
    void otherBackendsLeaveTheModuleOut() {
        this.contexts.withPropertyValues("factory.cloud=local").run(context -> assertThat(context).hasNotFailed()
                .doesNotHaveBean(GcpProperties.class)
                .doesNotHaveBean(GcpHttp.class)
                .doesNotHaveBean(MessageQueue.class)
                .doesNotHaveBean(MessageTopic.class)
                .doesNotHaveBean(ObjectStore.class)
                .doesNotHaveBean(SecretReader.class)
                .doesNotHaveBean(SpendStore.class));
    }

    /**
     * Without an endpoint each service calls Google's own host. The secret reader, the archive and
     * the spend store call nothing until they are used, so the context starts offline on a fixed token.
     */
    @Test
    void withoutAnEndpointEachServiceCallsGoogle() {
        this.contexts.withBean(Credentials.class, () -> GoogleCredentials.create(new AccessToken("ya29.test", null)))
                .withPropertyValues("factory.secrets.backend=gcp", "factory.archive.backend=gcp",
                        "factory.spend.backend=firestore", "factory.gcp.project=factory-prod")
                .run(context -> {
                    assertThat(context).hasNotFailed().hasSingleBean(FirestoreSpendStore.class);
                    assertThat(context.getBean("gcpSecretManager", GcpHttp.class).base())
                            .isEqualTo("https://secretmanager.googleapis.com");
                    assertThat(context.getBean("gcpStorage", GcpHttp.class).base())
                            .isEqualTo("https://storage.googleapis.com");
                });
    }

    @Test
    void anEmulatorNeverLooksUpGoogleCredentials() {
        this.contexts.withPropertyValues(onFloci("factory.cloud=gcp", "factory.spend.backend=firestore"))
                .run(context -> {
                    assertThat(context).hasNotFailed();
                    assertThat(context.getBean("gcpPubSub", GcpHttp.class).base()).isEqualTo(FLOCI.getEndpoint());
                    assertThat(context.getBeanFactory().containsSingleton("gcpCredentials")).isFalse();
                });
    }

    /**
     * Starts the secret reader without {@code factory.gcp.project}, which {@link GcpProperties}
     * requires, and checks that startup fails and names the property.
     */
    @Test
    void withoutAProjectStartupFails() {
        this.contexts.withPropertyValues("factory.secrets.backend=gcp", "factory.gcp.endpoint=" + FLOCI.getEndpoint())
                .run(context -> assertThat(context).hasFailed()
                        .getFailure()
                        .rootCause()
                        .hasMessageContaining("factory.gcp.project is required"));
    }

    private static String[] onFloci(String... properties) {
        return Stream.concat(Stream.of(properties),
                Stream.of("factory.gcp.endpoint=" + FLOCI.getEndpoint(), "factory.gcp.project=" + FLOCI.getProjectId()))
                .toArray(String[]::new);
    }

    @Configuration(proxyBeanMethods = false)
    @EnableConfigurationProperties(CloudProperties.class)
    static class CloudNames {
    }
}
