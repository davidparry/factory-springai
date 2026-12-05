package com.davidparry.factory.config;

import java.util.List;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tools.jackson.databind.json.JsonMapper;

import com.davidparry.factory.adapter.agent.ClasspathAgentPackLoader;
import com.davidparry.factory.adapter.archive.ObjectRunArchive;
import com.davidparry.factory.adapter.archive.ObjectStore;
import com.davidparry.factory.adapter.messages.InMemoryRunIntake;
import com.davidparry.factory.adapter.messages.InMemoryRunNotice;
import com.davidparry.factory.adapter.messages.IntakeCodec;
import com.davidparry.factory.adapter.messages.IntakePoller;
import com.davidparry.factory.adapter.messages.MessageQueue;
import com.davidparry.factory.adapter.messages.MessageTopic;
import com.davidparry.factory.adapter.messages.NoticeCodec;
import com.davidparry.factory.adapter.messages.QueueRunIntake;
import com.davidparry.factory.adapter.messages.TopicRunNotice;
import com.davidparry.factory.adapter.secrets.EnvSecretSource;
import com.davidparry.factory.adapter.secrets.SecretReader;
import com.davidparry.factory.adapter.secrets.StoredSecretSource;
import com.davidparry.factory.backend.BackendComponent;
import com.davidparry.factory.backend.ConditionalOnBackend;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AgentPack;
import com.davidparry.factory.domain.agent.Sleeper;
import com.davidparry.factory.domain.memory.MemoryStore;
import com.davidparry.factory.domain.run.IntakePump;
import com.davidparry.factory.domain.run.PromptScreen;
import com.davidparry.factory.domain.run.RunArchive;
import com.davidparry.factory.domain.run.RunDriver;
import com.davidparry.factory.domain.run.RunIntake;
import com.davidparry.factory.domain.run.RunNotice;
import com.davidparry.factory.domain.run.ScreenListener;
import com.davidparry.factory.domain.run.ScreenModel;
import com.davidparry.factory.domain.run.SecretSource;

/**
 * The run's intake, notices, archive and secret source, the {@link PromptScreen} for text sent to
 * the factory, and the {@link IntakePump} that turns each intake message into a board write and one
 * pass of the run. With a {@code local} backend the intake and notices stay in this process,
 * nothing is archived and secrets come from the process environment; any other backend's module
 * supplies a {@link MessageQueue} and {@link MessageTopic}, an {@link ObjectStore} or a
 * {@link SecretReader}, and the same wrapper here turns it into what the domain uses. An
 * {@link IntakePoller} drains the queue here only when messages use a backend other than
 * {@code local}; a local queue is drained by the application's intake endpoints when they are on.
 * The screen looks only for instruction overrides from its fixed list unless the {@code screen}
 * backend's module supplies a {@link ScreenModel}.
 */
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(CloudProperties.class)
public class CloudConfig {

    /**
     * Screens the requirements and every answer a person gives before any agent reads them; a
     * refusal escalates the run. It looks for an instruction override from a fixed list, refused
     * as {@code prompt-injection}. With a {@link ScreenModel}, which the {@code screen} backend's
     * module supplies, it also asks that model whether each text gives the AI instructions, asks
     * to hurt people or systems, or falls outside the scope of {@code readiness}, the agent that
     * reads it first: refused as {@code prompt-injection}, {@code harmful-request} or
     * {@code out-of-scope}, and as {@code screen-unavailable} when the model fails. Startup fails
     * when the {@code readiness} pack is missing or has no {@code scope}.
     */
    @Bean
    PromptScreen promptScreen(ObjectProvider<ScreenModel> models, ClasspathAgentPackLoader packs,
            ObjectProvider<ScreenListener> listeners) {
        ScreenListener listener = listeners.getIfAvailable(ScreenListener::none);
        return promptScreen(models, packs).listening(listener);
    }

    /** The screen with no listener, which the tests build directly. */
    PromptScreen promptScreen(ObjectProvider<ScreenModel> models, ClasspathAgentPackLoader packs) {
        ScreenModel model = models.getIfAvailable();
        return model == null ? new PromptScreen() : new PromptScreen(model, firstReaderScope(packs.load()));
    }

    /** The scope of {@code readiness}, which reads the requirements and people's answers first. */
    static String firstReaderScope(List<AgentPack> packs) {
        AgentPack reader = packs.stream()
                .filter(pack -> pack.id().equals(AgentId.READINESS))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException(
                        "The screen judges text against the scope of agent pack '%s', which is missing"
                                .formatted(AgentId.READINESS)));
        if (reader.scope() == null) {
            throw new IllegalStateException(("Agent pack '%s' reads text sent to the factory first, so the screen"
                    + " needs its scope: add scope: to its agent.md, or set factory.screen.backend=phrases")
                    .formatted(AgentId.READINESS));
        }
        return reader.scope();
    }

    @Bean
    IntakeCodec intakeCodec(JsonMapper json) {
        return new IntakeCodec(json);
    }

    @Bean
    NoticeCodec noticeCodec(JsonMapper json) {
        return new NoticeCodec(json);
    }

    @Bean
    @ConditionalOnBackend(component = BackendComponent.MESSAGES, value = "local")
    RunIntake localIntake() {
        return new InMemoryRunIntake();
    }

    @Bean
    @ConditionalOnBackend(component = BackendComponent.MESSAGES, value = "!local")
    RunIntake queueIntake(MessageQueue queue, IntakeCodec codec) {
        return new QueueRunIntake(queue, codec);
    }

    @Bean
    @ConditionalOnBackend(component = BackendComponent.MESSAGES, value = "local")
    RunNotice localNotice() {
        return new InMemoryRunNotice();
    }

    @Bean
    @ConditionalOnBackend(component = BackendComponent.MESSAGES, value = "!local")
    RunNotice topicNotice(MessageTopic topic, NoticeCodec codec) {
        return new TopicRunNotice(topic, codec);
    }

    /** Keeps nothing: the board itself is the record of a local run. */
    @Bean
    @ConditionalOnBackend(component = BackendComponent.ARCHIVE, value = "local")
    RunArchive localArchive() {
        return RunArchive.none();
    }

    /** One object per work in {@code factory.archive.bucket}, keyed by the work id. */
    @Bean
    @ConditionalOnBackend(component = BackendComponent.ARCHIVE, value = "!local")
    RunArchive objectArchive(ObjectStore objects, CloudProperties properties) {
        return new ObjectRunArchive(objects, properties.getArchive().getBucket());
    }

    /** Reads each secret from the process environment. */
    @Bean
    @ConditionalOnBackend(component = BackendComponent.SECRETS, value = "local")
    SecretSource localSecrets() {
        return new EnvSecretSource();
    }

    /** Resolves each named secret through the module's {@link SecretReader}. */
    @Bean
    @ConditionalOnBackend(component = BackendComponent.SECRETS, value = "!local")
    SecretSource storedSecrets(SecretReader reader) {
        return new StoredSecretSource(reader);
    }

    @Bean
    IntakePump intakePump(RunIntake intake, MemoryStore memory, RunDriver runs, GovernanceProperties governance) {
        return new IntakePump(intake, memory, runs, governance.owner());
    }

    /** Drains the intake queue on one daemon thread; a {@code local} intake has none here. */
    @Bean
    @ConditionalOnBackend(component = BackendComponent.MESSAGES, value = "!local")
    IntakePoller intakePoller(IntakePump pump, Sleeper sleeper) {
        return new IntakePoller(pump, sleeper);
    }
}
