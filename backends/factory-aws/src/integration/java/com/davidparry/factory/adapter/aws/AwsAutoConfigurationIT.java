package com.davidparry.factory.adapter.aws;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import io.floci.testcontainers.FlociContainer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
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
 * {@link AwsAutoConfiguration} on Floci: each component whose backend is {@code aws} or
 * {@code dynamodb} gets its AWS port, built from {@code factory.aws}, and no other component does.
 */
@Testcontainers
class AwsAutoConfigurationIT {

    @Container
    static final FlociContainer FLOCI = new FlociContainer(TestImages.FLOCI_AWS);

    private final ApplicationContextRunner contexts = new ApplicationContextRunner()
            .withUserConfiguration(CloudNames.class)
            .withConfiguration(AutoConfigurations.of(AwsAutoConfiguration.class));

    @Test
    void awsAndDynamodbPutEachComponentOnItsAwsPort() {
        this.contexts.withPropertyValues(onFloci("factory.cloud=aws", "factory.spend.backend=dynamodb",
                "factory.messages.queue=factory-runs-config", "factory.archive.bucket=factory-runs-config"))
                .run(context -> {
                    assertThat(context.getBean(MessageQueue.class)).isInstanceOf(SqsMessageQueue.class);
                    assertThat(context.getBean(MessageTopic.class)).isInstanceOf(SnsMessageTopic.class);
                    assertThat(context.getBean(ObjectStore.class)).isInstanceOf(S3ObjectStore.class);
                    assertThat(context.getBean(SecretReader.class)).isInstanceOf(AwsSecretReader.class);
                    assertThat(context.getBean(SpendStore.class)).isInstanceOf(DynamoSpendStore.class);

                    WorkId work = new WorkId("aws-config");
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
    void eachComponentChoosesAwsOnItsOwn() {
        this.contexts.withPropertyValues(onFloci("factory.messages.backend=aws")).run(context -> assertThat(context)
                .hasSingleBean(MessageQueue.class)
                .hasSingleBean(MessageTopic.class)
                .doesNotHaveBean(ObjectStore.class)
                .doesNotHaveBean(SecretReader.class)
                .doesNotHaveBean(SpendStore.class));
        this.contexts.withPropertyValues(onFloci("factory.spend.backend=dynamodb")).run(context -> assertThat(context)
                .hasSingleBean(SpendStore.class)
                .doesNotHaveBean(MessageQueue.class)
                .doesNotHaveBean(ObjectStore.class));
    }

    @Test
    void otherBackendsLeaveTheModuleOut() {
        this.contexts.withPropertyValues("factory.cloud=local").run(context -> assertThat(context).hasNotFailed()
                .doesNotHaveBean(AwsProperties.class)
                .doesNotHaveBean(MessageQueue.class)
                .doesNotHaveBean(MessageTopic.class)
                .doesNotHaveBean(ObjectStore.class)
                .doesNotHaveBean(SecretReader.class)
                .doesNotHaveBean(SpendStore.class));
    }

    /**
     * The secret reader calls AWS only on a read, so the context starts without reaching a region.
     * Without keys the SDK reads the AWS profile, so the machine's own is swapped for an empty one.
     */
    @Test
    void withoutAnEndpointOrKeysTheClientsAreBuiltForTheRegion(@TempDir Path directory) throws IOException {
        Path emptyProfile = Files.createFile(directory.resolve("config"));
        this.contexts.withSystemProperties("aws.configFile=" + emptyProfile)
                .withPropertyValues("factory.secrets.backend=aws", "factory.aws.region=eu-west-1")
                .run(context -> assertThat(context).hasNotFailed()
                        .getBean(SecretReader.class)
                        .isInstanceOf(AwsSecretReader.class));
    }

    @Test
    void oneKeyWithoutTheOtherFailsStartup() {
        this.contexts.withPropertyValues("factory.secrets.backend=aws", "factory.aws.access-key=AKIDEXAMPLE")
                .run(context -> assertThat(context).hasFailed()
                        .getFailure()
                        .rootCause()
                        .hasMessageContaining("both an access key and a secret key"));
    }

    private static String[] onFloci(String... properties) {
        return Stream.concat(Stream.of(properties), Stream.of(
                "factory.aws.endpoint=" + FLOCI.getEndpoint(),
                "factory.aws.region=" + FLOCI.getRegion(),
                "factory.aws.access-key=" + FLOCI.getAccessKey(),
                "factory.aws.secret-key=" + FLOCI.getSecretKey())).toArray(String[]::new);
    }

    @Configuration(proxyBeanMethods = false)
    @EnableConfigurationProperties(CloudProperties.class)
    static class CloudNames {
    }
}
