package com.davidparry.factory.adapter.agent;

import java.io.IOException;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.core.io.DefaultResourceLoader;

import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.CheckId;
import com.davidparry.factory.domain.agent.CompiledProfile;
import com.davidparry.factory.domain.agent.ProfileCompiler;
import com.davidparry.factory.domain.agent.ProfileRule;
import com.davidparry.factory.domain.agent.RuleKind;
import com.davidparry.factory.domain.design.DesignGuard;
import com.davidparry.factory.domain.design.DesignReviewGuard;
import com.davidparry.factory.domain.design.RiskGuard;
import com.davidparry.factory.domain.design.TaskPlanGuard;
import com.davidparry.factory.domain.design.TechnicalDesignGuard;
import com.davidparry.factory.domain.design.TraceabilityGuard;
import com.davidparry.factory.domain.readiness.ArchitectureBriefGuard;
import com.davidparry.factory.domain.readiness.CatalogGuard;
import com.davidparry.factory.domain.readiness.ReadinessGuard;
import com.davidparry.factory.domain.testing.ArchitectureReviewGuard;
import com.davidparry.factory.domain.testing.RedTestsGuard;
import com.davidparry.factory.domain.testing.ScenarioGuard;
import com.davidparry.factory.domain.testing.TestSetupGuard;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;
import static org.assertj.core.api.Assertions.tuple;

class ClasspathProfileLoaderTest {

    private static final String GUARDED = """
            rules:
              - id: guarded
                kind: hard-constraint
                text: A READY verdict cites a criterion.
                agents: [readiness]
                checks: [readiness-guard]
            """;

    private final ClasspathProfileLoader shipped = new ClasspathProfileLoader(new DefaultResourceLoader(),
            new ProfileCompiler());

    @TempDir
    Path classpath;

    @Test
    void theShippedDefaultsBindEachGuardedAgentToItsGuardAndSendNoModelAWord() {
        CompiledProfile profile = this.shipped.load(null);

        assertThat(profile.rules()).hasSize(13).extracting(ProfileRule::kind).containsOnly(RuleKind.HARD_CONSTRAINT);
        assertThat(Map.ofEntries(Map.entry(AgentId.READINESS, ReadinessGuard.CHECK),
                Map.entry(AgentId.REQUIREMENTS_CATALOG, CatalogGuard.CHECK),
                Map.entry(AgentId.ARCHITECTURE_SURVEY, ArchitectureBriefGuard.CHECK),
                Map.entry(AgentId.DESIGN_COMPONENTS, DesignGuard.CHECK), Map.entry(AgentId.DESIGN_RISKS, RiskGuard.CHECK),
                Map.entry(AgentId.DESIGN_TASK_PLAN, TaskPlanGuard.CHECK),
                Map.entry(AgentId.TRACEABILITY, TraceabilityGuard.CHECK),
                Map.entry(AgentId.ARCHITECTURE_DESIGN_REVIEW, DesignReviewGuard.CHECK),
                Map.entry(AgentId.DESIGN_TECHNICAL, TechnicalDesignGuard.CHECK),
                Map.entry(AgentId.TESTS_SETUP, TestSetupGuard.CHECK), Map.entry(AgentId.TESTS_SCENARIOS, ScenarioGuard.CHECK),
                Map.entry(AgentId.TESTS_UNIT, RedTestsGuard.CHECK),
                Map.entry(AgentId.ARCHITECTURE_REVIEW, ArchitectureReviewGuard.CHECK)))
                .allSatisfy((agent, check) -> {
                    assertThat(profile.checksFor(agent)).as(agent.value()).containsExactly(check);
                    assertThat(profile.instructionsFor(agent)).as(agent.value()).isEmpty();
                });
        assertThat(profile.checksFor(AgentId.MEMORY_SELECTOR)).isEmpty();
    }

    @Test
    void aProjectsOverlayIsLaidOnTheDefaults() {
        CompiledProfile profile = this.shipped.load(" ledger ");

        assertThat(profile.rules()).hasSize(15);
        assertThat(profile.instructionsFor(AgentId.DESIGN_TECHNICAL)).isEqualTo("""
                ## Profile
                - Required: State every amount in minor units, such as cents, never as a decimal.
                - Default: Name the currency of every amount a change touches.""");
        assertThat(profile.checksFor(AgentId.DESIGN_TECHNICAL)).containsExactly(TechnicalDesignGuard.CHECK);
        assertThat(profile.instructionsFor(AgentId.READINESS)).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = { "", "  " })
    void aBlankProjectIsTheDefaultsAlone(String project) {
        assertThat(this.shipped.load(project)).isEqualTo(this.shipped.load(null));
    }

    @ParameterizedTest
    @ValueSource(strings = { "../factory", "Ledger", "ledger/eu", "ledger..eu", "ledger eu" })
    void aProjectThatIsNotLowercaseWordsIsRefusedSoItReachesNoOtherDirectory(String project) {
        assertThatIllegalStateException().isThrownBy(() -> this.shipped.load(project))
                .withMessage("A profile project is lowercase words joined by dots or dashes, such as billing, not '%s'",
                        project);
    }

    @Test
    void aMissingDefaultsFileOrOverlayIsRefused() throws IOException {
        assertThatIllegalStateException().isThrownBy(() -> loaderOver(this.classpath).load(null))
                .withMessage("No profile at classpath:profiles/factory.yml");

        write("profiles/factory.yml", GUARDED);
        assertThatIllegalStateException().isThrownBy(() -> loaderOver(this.classpath).load("billing"))
                .withMessage("No profile at classpath:profiles/projects/billing.yml");
    }

    @ParameterizedTest
    @ValueSource(strings = { "", "# No rules yet.\n", "rules:\n", "rules: []\n" })
    void aFileWithoutRulesHoldsNone(String text) throws IOException {
        write("profiles/factory.yml", text);

        assertThat(loaderOver(this.classpath).load(null)).isEqualTo(CompiledProfile.empty());
    }

    @Test
    void namesAreTrimmedAndBlankOnesDropped() throws IOException {
        write("profiles/factory.yml", """
                rules:
                  - id: guarded
                    kind: Hard-Constraint
                    text: A READY verdict cites a criterion.
                    agents: [" readiness ", " "]
                    checks: [readiness-guard, ""]
                """);

        assertThat(loaderOver(this.classpath).load(null).rules())
                .extracting(ProfileRule::id, ProfileRule::kind, ProfileRule::agents, ProfileRule::checks)
                .containsExactly(tuple("guarded", RuleKind.HARD_CONSTRAINT, List.of(AgentId.READINESS),
                        List.of(new CheckId("readiness-guard"))));
    }

    @Test
    void anOverlayThatWeakensADefaultStopsStartup() throws IOException {
        write("profiles/factory.yml", GUARDED);
        write("profiles/projects/billing.yml", """
                rules:
                  - id: guarded
                    kind: preference
                    text: A READY verdict may cite a criterion.
                """);

        assertThatIllegalStateException().isThrownBy(() -> loaderOver(this.classpath).load("billing"))
                .withMessage("The profile has rules that conflict: rule 'guarded' in profiles/projects/billing.yml "
                        + "weakens the hard constraint in profiles/factory.yml");
    }

    @Test
    void aFileThatIsNotAMappingIsRefused() throws IOException {
        write("profiles/factory.yml", "- id: guarded\n");

        assertThatIllegalStateException().isThrownBy(() -> loaderOver(this.classpath).load(null))
                .withMessage("profiles/factory.yml must be a YAML mapping with a rules list");
    }

    @Test
    void aKeyNothingReadsIsRefusedRatherThanIgnored() throws IOException {
        write("profiles/factory.yml", "rule:\n  - id: guarded\n");
        assertThatIllegalStateException().isThrownBy(() -> loaderOver(this.classpath).load(null))
                .withMessage("profiles/factory.yml has unknown keys [rule] in the file; use rules");

        write("profiles/factory.yml", "rules:\n  - id: tone\n    kind: default\n    text: Be brief.\n    agent: [x]\n");
        assertThatIllegalStateException().isThrownBy(() -> loaderOver(this.classpath).load(null))
                .withMessage("profiles/factory.yml has unknown keys [agent] in rules[0]; "
                        + "use id, kind, text, agents or checks");
    }

    @Test
    void aRuleThatIsNotAMappingOrHasAnUnknownKindIsRefused() throws IOException {
        write("profiles/factory.yml", "rules: [be brief]\n");
        assertThatIllegalStateException().isThrownBy(() -> loaderOver(this.classpath).load(null))
                .withMessage("profiles/factory.yml needs a mapping under rules[0]");

        write("profiles/factory.yml", "rules:\n  - id: tone\n    kind: sometimes\n    text: Be brief.\n");
        assertThatIllegalStateException().isThrownBy(() -> loaderOver(this.classpath).load(null))
                .withMessage("profiles/factory.yml has 'sometimes' in rules[0].kind; "
                        + "use one of hard-constraint, required-procedure, default or preference");
    }

    @Test
    void aRuleWithoutAKindOrThatIsNotWholeIsRefused() throws IOException {
        write("profiles/factory.yml", "rules:\n  - id: tone\n    text: Be brief.\n");
        assertThatIllegalStateException().isThrownBy(() -> loaderOver(this.classpath).load(null))
                .withMessage("profiles/factory.yml has rule 'tone' without a kind; "
                        + "use hard-constraint, required-procedure, default or preference");

        write("profiles/factory.yml", "rules:\n  - id: Tone\n    kind: default\n    text: Be brief.\n");
        assertThatIllegalStateException().isThrownBy(() -> loaderOver(this.classpath).load(null))
                .withMessage("profiles/factory.yml has an invalid rule: "
                        + "A rule id is lowercase words joined by dashes, such as cite-criteria, not 'Tone'");

        write("profiles/factory.yml", "rules:\n  - id: tone\n    kind: hard-constraint\n    text: Be brief.\n");
        assertThatIllegalStateException().isThrownBy(() -> loaderOver(this.classpath).load(null))
                .withMessage("profiles/factory.yml has an invalid rule: "
                        + "Rule 'tone' is a hard constraint, so it names the checks that enforce it");
    }

    @Test
    void theLoaderIsGivenWhereToReadAndHowToCompile() {
        assertThatNullPointerException()
                .isThrownBy(() -> new ClasspathProfileLoader(null, new ProfileCompiler())).withMessage("resources");
        assertThatNullPointerException()
                .isThrownBy(() -> new ClasspathProfileLoader(new DefaultResourceLoader(), null)).withMessage("compiler");
    }

    private void write(String path, String text) throws IOException {
        Path file = this.classpath.resolve(path);
        Files.createDirectories(file.getParent());
        Files.writeString(file, text);
    }

    private static ClasspathProfileLoader loaderOver(Path root) throws IOException {
        ClassLoader onlyRoot = new URLClassLoader(new URL[] { root.toUri().toURL() }, null);
        return new ClasspathProfileLoader(new DefaultResourceLoader(onlyRoot), new ProfileCompiler());
    }
}
