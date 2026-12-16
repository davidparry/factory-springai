package com.davidparry.factory.arch;

import java.util.List;
import java.util.UUID;
import java.util.logging.Logger;

import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.lang.ArchRule;
import org.junit.jupiter.api.Test;
import org.springframework.ai.agent.ExecutionContext;
import org.springframework.ai.ollama.api.OllamaApi;
import org.springframework.context.ApplicationContext;
import tools.jackson.dataformat.yaml.YAMLMapper;

import com.davidparry.factory.adapter.memory.InMemoryMemoryStore;
import com.davidparry.factory.arch.fixture.DrivesTheAgentRuntime;
import com.davidparry.factory.arch.fixture.LogsThroughJavaUtilLogging;
import com.davidparry.factory.arch.fixture.ReachesAProviderSdk;
import com.davidparry.factory.arch.fixture.ReadsTheSystemClock;
import com.davidparry.factory.arch.fixture.purity.domain.KeepsToThePorts;
import com.davidparry.factory.arch.fixture.purity.domain.MintsItsOwnIds;
import com.davidparry.factory.arch.fixture.purity.domain.ReachesABackendSdk;
import com.davidparry.factory.arch.fixture.purity.domain.ReachesAnAdapter;
import com.davidparry.factory.arch.fixture.purity.domain.ReachesConfiguration;
import com.davidparry.factory.arch.fixture.purity.domain.ReachesSpringInfrastructure;
import com.davidparry.factory.arch.fixture.purity.domain.SleepsOnItsOwn;
import com.davidparry.factory.config.CanaryProperties;

import static org.assertj.core.api.Assertions.assertThat;

/** Each rule of {@link ArchitectureTest} refuses a class that breaks it, and lets one that keeps it through. */
class ArchitectureRulesTest {

    private static final List<ArchRule> RULES = List.of(ArchitectureTest.domainIsFreeOfBackendSdks,
            ArchitectureTest.domainDoesNotDependOnAdapters, ArchitectureTest.domainIsFreeOfSpringBootInfrastructure,
            ArchitectureTest.domainDoesNotDependOnConfig, ArchitectureTest.domainIdsAreNotRandom,
            ArchitectureTest.domainPausesThroughTheSleeper, ArchitectureTest.timeIsReadThroughAnInjectedClock,
            ArchitectureTest.nothingUsesJavaUtilLogging, ArchitectureTest.agentRuntimeStaysInTheGraphAdapter,
            ArchitectureTest.providerSdksStayBehindTheirProviderSupport);

    @Test
    void aDomainClassThatKeepsToThePortsPassesEveryRule() {
        for (ArchRule rule : RULES) {
            assertThat(details(rule, KeepsToThePorts.class)).as(rule.getDescription()).isEmpty();
        }
    }

    @Test
    void aDomainClassThatReachesABackendSdkIsRefused() {
        assertThat(details(ArchitectureTest.domainIsFreeOfBackendSdks, ReachesABackendSdk.class))
            .anySatisfy(detail -> assertThat(detail).contains(ReachesABackendSdk.class.getName())
                .contains(YAMLMapper.class.getName()));
    }

    @Test
    void aDomainClassThatBuildsAnAdapterIsRefused() {
        assertThat(details(ArchitectureTest.domainDoesNotDependOnAdapters, ReachesAnAdapter.class))
            .anySatisfy(detail -> assertThat(detail).contains(ReachesAnAdapter.class.getName())
                .contains(InMemoryMemoryStore.class.getName()));
    }

    @Test
    void aDomainClassThatUsesTheApplicationContextIsRefused() {
        assertThat(details(ArchitectureTest.domainIsFreeOfSpringBootInfrastructure, ReachesSpringInfrastructure.class))
            .anySatisfy(detail -> assertThat(detail).contains(ReachesSpringInfrastructure.class.getName())
                .contains(ApplicationContext.class.getName()));
    }

    @Test
    void aDomainClassThatReadsConfigurationIsRefused() {
        assertThat(details(ArchitectureTest.domainDoesNotDependOnConfig, ReachesConfiguration.class))
            .anySatisfy(detail -> assertThat(detail).contains(ReachesConfiguration.class.getName())
                .contains(CanaryProperties.class.getName()));
    }

    @Test
    void aDomainClassThatMintsARandomIdIsRefused() {
        assertThat(details(ArchitectureTest.domainIdsAreNotRandom, MintsItsOwnIds.class))
            .anySatisfy(detail -> assertThat(detail).contains(MintsItsOwnIds.class.getName())
                .contains(UUID.class.getName() + ".randomUUID()"));
    }

    @Test
    void aDomainClassThatSleepsIsRefused() {
        assertThat(details(ArchitectureTest.domainPausesThroughTheSleeper, SleepsOnItsOwn.class))
            .anySatisfy(detail -> assertThat(detail).contains(SleepsOnItsOwn.class.getName())
                .contains(Thread.class.getName() + ".sleep(long)"));
    }

    @Test
    void readingTheSystemClockIsRefused() {
        assertThat(details(ArchitectureTest.timeIsReadThroughAnInjectedClock, ReadsTheSystemClock.class))
            .anySatisfy(detail -> assertThat(detail).contains(ReadsTheSystemClock.class.getName())
                .contains(System.class.getName() + ".currentTimeMillis()"));
    }

    @Test
    void loggingThroughJavaUtilLoggingIsRefused() {
        assertThat(details(ArchitectureTest.nothingUsesJavaUtilLogging, LogsThroughJavaUtilLogging.class))
            .anySatisfy(detail -> assertThat(detail).contains(LogsThroughJavaUtilLogging.class.getName())
                .contains(Logger.class.getName()));
    }

    @Test
    void reachingTheAgentRuntimeOutsideTheGraphAdapterIsRefused() {
        assertThat(details(ArchitectureTest.agentRuntimeStaysInTheGraphAdapter, DrivesTheAgentRuntime.class))
            .anySatisfy(detail -> assertThat(detail).contains(DrivesTheAgentRuntime.class.getName())
                .contains(ExecutionContext.class.getName()));
    }

    @Test
    void reachingAProviderSdkOutsideItsSupportIsRefused() {
        assertThat(details(ArchitectureTest.providerSdksStayBehindTheirProviderSupport, ReachesAProviderSdk.class))
            .anySatisfy(detail -> assertThat(detail).contains(ReachesAProviderSdk.class.getName())
                .contains(OllamaApi.class.getName()));
    }

    private static List<String> details(ArchRule rule, Class<?> fixture) {
        return rule.evaluate(new ClassFileImporter().importClasses(fixture)).getFailureReport().getDetails();
    }
}
