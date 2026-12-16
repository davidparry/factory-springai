package com.davidparry.factory.adapter.agent;

import java.io.IOException;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.core.io.DefaultResourceLoader;
import org.yaml.snakeyaml.Yaml;

import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AgentPack;
import com.davidparry.factory.domain.agent.AskCondition;
import com.davidparry.factory.domain.agent.AskRule;
import com.davidparry.factory.domain.agent.HumanOutcome;
import com.davidparry.factory.domain.agent.HumanRules;
import com.davidparry.factory.domain.agent.PageValues;
import com.davidparry.factory.domain.agent.TryLimit;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.MemoryRead;
import com.davidparry.factory.domain.memory.ReadMode;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

class HumanBlockTest {

    private static final AgentId DESIGN = new AgentId("design.components");

    private static final JsonMapper JSON = JsonMapper.builder().build();

    @TempDir
    Path classpath;

    @Test
    void aPackWithoutTheBlockNeverAsks() {
        assertThat(HumanBlock.parse(DESIGN, null).isEmpty()).isTrue();
    }

    @Test
    void everyConditionIsReadInOrderWithItsDefaults() {
        HumanRules rules = parse("""
                notify: [design-review]
                ask:
                  - when: always
                  - when: failed
                  - when: { tries: 3, kinds: [semantic] }
                  - when: { tries: 2 }
                """);

        assertThat(rules.ask()).extracting(AskRule::position).containsExactly(1, 2, 3, 4);
        assertThat(rules.ask().get(0).when()).isInstanceOf(AskCondition.Always.class);
        assertThat(rules.ask().get(1).when()).isInstanceOf(AskCondition.Failed.class);
        assertThat(rules.ask().get(2).when()).isEqualTo(new AskCondition.Tries(3, Set.of("semantic")));
        assertThat(rules.ask().get(3).when()).isEqualTo(new AskCondition.Tries(2, Set.of("semantic", "transient")));
        assertThat(rules.ask().get(0).page().outcomes()).containsExactly(HumanOutcome.APPROVE,
                HumanOutcome.NEEDS_INFO, HumanOutcome.REJECT);
        assertThat(rules.ask().get(1).page().outcomes()).containsExactly(HumanOutcome.PROCEED,
                HumanOutcome.NEEDS_INFO, HumanOutcome.REJECT);
        assertThat(rules.expires()).isEqualTo(Duration.ofHours(72));
        assertThat(rules.maxReruns()).isEqualTo(2);
        assertThat(rules.inboxes()).containsExactly("design-review");
        assertThat(rules.inboxesFor(rules.ask().getFirst())).containsExactly("design-review");
        assertThat(rules.tryLimits()).containsExactly(new TryLimit(3, 3, Set.of("semantic")),
                new TryLimit(4, 2, Set.of("semantic", "transient")));
        assertThat(rules.review()).hasSize(1);
        assertThat(rules.failed()).isPresent();
    }

    @Test
    void theDefaultPagesShowTheFactsAndTheDefaultFormAsksForANote() {
        HumanRules rules = parse("""
                ask:
                  - when: always
                  - when: failed
                """);

        String review = rules.ask().get(0).page().template().render(new PageValues("REQ-1", "design.components",
                "design.components#1", "", 0, "{\"components\":[\"ledger\"]}"));
        String failure = rules.ask().get(1).page().template().render(new PageValues("REQ-1", "design.components",
                "design.components#1", "schema-invalid", 2, ""));
        JsonNode schema = JSON.readTree(rules.ask().get(0).page().schema());
        JsonNode ui = JSON.readTree(rules.ask().get(0).page().ui());

        assertThat(review).contains("<strong>design.components</strong>").contains("<strong>REQ-1</strong>")
                .contains("<pre><code class=\"language-json\">").contains("ledger");
        assertThat(failure).contains("<strong>schema-invalid</strong>").contains("2 failed tries");
        assertThat(schema.path("properties").path("outcome").path("enum").toString())
                .isEqualTo("[\"approve\",\"needs-info\",\"reject\"]");
        assertThat(schema.path("properties").has("comment")).isTrue();
        assertThat(schema.path("additionalProperties").asBoolean(true)).isFalse();
        assertThat(schema.path("allOf").get(0).path("then").path("required").toString()).isEqualTo("[\"comment\"]");
        assertThat(ui.path("comment").path("ui:widget").asString()).isEqualTo("textarea");
        assertThat(ui.path("outcome").path("ui:widget").asString()).isEqualTo("hidden");
    }

    @Test
    void aConfirmRuleAsksBeforeDesignOnItsOwnPageAndNotAfterATry() {
        HumanRules rules = parse("""
                ask:
                  - when: always
                  - when: confirm
                """);
        AskRule confirm = rules.ask().get(1);

        assertThat(confirm.when()).isInstanceOf(AskCondition.Confirm.class);
        assertThat(rules.confirm()).contains(confirm);
        assertThat(rules.review()).as("an always rule still reviews each success").singleElement()
                .isSameAs(rules.ask().getFirst());
        assertThat(confirm.page().outcomes()).containsExactly(HumanOutcome.APPROVE, HumanOutcome.NEEDS_INFO,
                HumanOutcome.REJECT);
        assertThat(confirm.page().template().render(new PageValues("REQ-1", "requirements.catalog",
                "requirements.catalog#1", "ASK-001 in requirements/requirements.json: Refunds are audited.", 0, "")))
                .contains("Design starts only from requirements a person confirmed")
                .contains("ASK-001 in requirements/requirements.json: Refunds are audited.");
        assertThat(parse("ask: [{ when: always }]").confirm()).isEmpty();
        refused("ask: [{ when: confirm }, { when: confirm }]",
                "has human.ask[2] (confirm), which can never ask, because human.ask[1] (confirm) asks first");
    }

    @Test
    void anOutputRuleChecksTheOutputAgainstItsSchemaKeysAsWritten() {
        HumanRules rules = parse("""
                ask:
                  - when:
                      output:
                        type: object
                        properties:
                          confidence: { type: number, exclusiveMaximum: 0.7 }
                        required: [confidence]
                """);

        AskCondition.Output output = (AskCondition.Output) rules.ask().getFirst().when();

        assertThat(output.schema()).contains("exclusiveMaximum");
        assertThat(output.check().matches("{\"confidence\":0.5}")).isTrue();
        assertThat(output.check().matches("{\"confidence\":0.9}")).isFalse();
        assertThat(output.check().matches("{}")).isFalse();
        assertThat(output.check().matches("not json")).isFalse();
        assertThat(output.check().matches("")).isFalse();
    }

    @Test
    void aRuleCarriesItsOwnPageOutcomesFormAndInboxes() {
        HumanRules rules = parse("""
                expires: 30m
                maxReruns: 1
                ask:
                  - when: always
                    page: |
                      Check **{{output/components/0}}** for {{work}}.
                    outcomes: [approve, reject]
                    answer:
                      properties:
                        reviewer: { type: string, title: Reviewer }
                        severity: { type: string, enum: [low, high] }
                      required-for:
                        reject: [reviewer]
                    ui:
                      reviewer: { widget: text, placeholder: Your name, help: Who checked it }
                    notify: [on-call]
                """);

        AskRule rule = rules.ask().getFirst();
        JsonNode schema = JSON.readTree(rule.page().schema());
        JsonNode ui = JSON.readTree(rule.page().ui());

        assertThat(rules.expires()).isEqualTo(Duration.ofMinutes(30));
        assertThat(rules.maxReruns()).isEqualTo(1);
        assertThat(rule.page().outcomes()).containsExactly(HumanOutcome.APPROVE, HumanOutcome.REJECT);
        assertThat(rule.inboxes()).containsExactly("on-call");
        assertThat(rules.inboxesFor(rule)).containsExactly("on-call");
        assertThat(rule.page().template().render(new PageValues("REQ-<1>", "a", "s", "", 0,
                "{\"components\":[\"<ledger>\"]}"))).isEqualTo("<p>Check <strong>&lt;ledger&gt;</strong> for REQ-&lt;1&gt;.</p>\n");
        assertThat(schema.path("properties").has("comment")).isFalse();
        assertThat(schema.path("properties").path("severity").path("enum").size()).isEqualTo(2);
        assertThat(schema.path("allOf").get(0).path("if").path("properties").path("outcome").path("const")
                .asString()).isEqualTo("reject");
        assertThat(ui.path("reviewer").path("ui:placeholder").asString()).isEqualTo("Your name");
        assertThat(ui.path("reviewer").path("ui:help").asString()).isEqualTo("Who checked it");
    }

    @Test
    void theLoaderReadsTheBlockAndAddsTheDecisionsSlice() throws IOException {
        write("agents/design-components/agent.md", """
                ---
                id: design.components
                model-role: decision
                memories:
                  read: [requirements]
                human:
                  notify: [team]
                  ask:
                    - when: always
                      answer:
                        properties:
                          reviewNote: { type: string, maxLength: 200 }
                ---
                """);
        write("agents/design-components/system.md", "You design.");

        AgentPack pack = loaderOver(this.classpath).load().getFirst();

        assertThat(pack.human().ask()).hasSize(1);
        assertThat(pack.reads()).extracting(MemoryRead::slice).containsExactly(MemoryId.REQUIREMENTS,
                MemoryId.HUMAN_DECISIONS);
        assertThat(pack.reads().getLast().mode()).isEqualTo(ReadMode.ALL);
        assertThat(pack.human().ask().getFirst().page().schema()).contains("\"reviewNote\"").contains("\"maxLength\"");
    }

    @Test
    void aPackThatAlreadyReadsDecisionsKeepsItsOwnRead() throws IOException {
        write("agents/judge/agent.md", """
                ---
                id: judge
                model-role: decision
                memories:
                  read: [human-decisions]
                human:
                  notify: [team]
                  ask: [{ when: failed }]
                ---
                """);
        write("agents/judge/system.md", "You judge.");

        AgentPack pack = loaderOver(this.classpath).load().getFirst();

        assertThat(pack.reads()).singleElement().satisfies(read -> assertThat(read.mode()).isEqualTo(ReadMode.LATEST));
    }

    @Test
    void theMemorySelectorAndImprovementAgentsCannotAsk() {
        assertThatIllegalStateException()
                .isThrownBy(() -> HumanBlock.parse(AgentId.MEMORY_SELECTOR, yaml("ask: [{ when: always }]")))
                .withMessage("Agent pack 'memory-selector' cannot have a human block, because no run waits on it");
        assertThatIllegalStateException()
                .isThrownBy(() -> HumanBlock.parse(AgentId.IMPROVEMENT_DRAFT, yaml("ask: [{ when: always }]")))
                .withMessageContaining("improvement.draft' cannot have a human block");
    }

    @Test
    void unknownKeysAreRefusedAtEveryLevel() {
        refused("ask: [{ when: always }]\nnotfiy: [x]", "has unknown keys [notfiy] in human; use");
        refused("ask: [{ when: always, pages: x }]", "has unknown keys [pages] in human.ask[1]");
        refused("ask: [{ when: { tries: 2, kind: [semantic] } }]", "has unknown keys [kind] in human.ask[1].when");
        refused("ask: [{ when: always, answer: { fields: {} } }]", "has unknown keys [fields] in human.ask[1].answer");
        refused("ask: [{ when: always, ui: { comment: { style: x } } }]",
                "has unknown keys [style] in human.ask[1].ui.comment");
        refused("ask: [{ when: always }]\nmax-reruns: 1\nmaxReruns: 2", "sets max-reruns twice in human");
    }

    @Test
    void aBlockNeedsRulesThatSayWhen() {
        refused("notify: [x]", "needs at least one rule under human.ask");
        refused("ask: []", "needs at least one rule under human.ask");
        refused("ask: [always]", "needs a mapping under human.ask[1]");
        refused("ask: [{ page: x }]",
                "needs human.ask[1].when: always, confirm, failed, { tries: <n> } or { output: <schema> }");
        refused("ask: [{ when: sometimes }]", "has 'sometimes' in human.ask[1].when; use always, confirm, failed");
        refused("ask: [{ when: { tries: 2, output: {} } }]", "needs exactly one of output or tries in human.ask[1].when");
        refused("ask: [{ when: {} }]", "needs exactly one of output or tries in human.ask[1].when");
        refused("ask: [{ when: { output: {}, kinds: [semantic] } }]", "has kinds in human.ask[1].when");
        refused("ask: [{ when: { tries: 0 } }]", "has '0' in human.ask[1].when.tries; use a whole number of at least 1");
        refused("ask: [{ when: { tries: two } }]", "has 'two' in human.ask[1].when.tries");
        refused("ask: [{ when: { tries: ~ } }]", "has 'null' in human.ask[1].when.tries; use a whole number of at least 1");
        refused("ask: [{ when: { tries: 2, kinds: [fatal] } }]", "has [fatal] in human.ask[1].when.kinds; use");
        refused("human: x", "has unknown keys [human] in human");
    }

    @Test
    void outcomesComeFromTheRulesSide() {
        refused("ask: [{ when: always, outcomes: [proceed] }]",
                "has 'proceed' in human.ask[1].outcomes; a review rule offers approve, needs-info or reject");
        refused("ask: [{ when: failed, outcomes: [approve] }]", "a failure rule offers proceed, needs-info or reject");
        refused("ask: [{ when: always, outcomes: [approve, approve] }]", "names approve twice in human.ask[1].outcomes");
        refused("ask: [{ when: always, outcomes: [] }]", "has no outcomes in human.ask[1].outcomes");
        refused("ask: [{ when: always, outcomes: [reject] }]", "has an invalid human.ask[1]");
        refused("ask: [{ when: always, outcomes: [{ a: b }] }]", "in human.ask[1].outcomes; use a name");
        refused("ask: [{ when: always, outcomes: [maybe] }]",
                "has 'maybe' in human.ask[1].outcomes; a review rule offers approve, needs-info or reject");
        refused("ask: [{ when: always, outcomes: [~] }]", "has 'null' in human.ask[1].outcomes; use a name");
        refused("ask: [{ when: always, outcomes: [[approve]] }]", "has '[approve]' in human.ask[1].outcomes; use a name");
    }

    @Test
    void aBlankHintIsLeftOff() {
        AskRule rule = parse("""
                ask:
                  - when: always
                    answer:
                      properties:
                        reviewer: { type: string }
                    ui:
                      reviewer: { widget: text, help: ' ' }
                """).ask().getFirst();

        JsonNode ui = JSON.readTree(rule.page().ui());
        assertThat(ui.path("reviewer").path("ui:widget").asString()).isEqualTo("text");
        assertThat(ui.path("reviewer").has("ui:help")).isFalse();
    }

    @Test
    void pagesAndFormsAreCheckedWhenThePackLoads() {
        refused("ask: [{ when: always, page: '  ' }]", "has a blank human.ask[1].page");
        refused("ask: [{ when: always, page: 'Hi {{name}}' }]", "{{name}} is not a placeholder; use one of");
        refused("ask: [{ when: always, page: '[open]({{output/url}})' }]",
                "{{output/url}} can stand only in the page's text, not in a link or image address");
        refused("ask: [{ when: always, page: 'See {{output~x}}' }]", "{{output~x}} is not a placeholder");
        refused("ask: [{ when: always, answer: { properties: { outcome: { type: string } } } }]",
                "answer.properties cannot name outcome");
        refused("ask: [{ when: always, answer: { properties: { 1st: { type: string } } } }]", "answer field 1st is a letter");
        refused("ask: [{ when: always, answer: { properties: { note: text } } }]", "answer field note is a JSON Schema");
        refused("ask: [{ when: always, answer: { properties: [] } }]", "answer.properties is a mapping");
        refused("ask: [{ when: always, answer: { required-for: { proceed: [comment] } } }]",
                "answer.required-for names proceed, which the rule does not offer");
        refused("ask: [{ when: always, answer: { required-for: { reject: [why] } } }]",
                "answer.required-for.reject names why, which is not an answer field");
        refused("ask: [{ when: always, answer: { required-for: { reject: [] } } }]",
                "answer.required-for.reject lists at least one field");
        refused("ask: [{ when: always, answer: { required-for: [reject] } }]",
                "needs a mapping under human.ask[1].answer.required-for");
        refused("ask: [{ when: always, ui: { why: { widget: text } } }]", "ui names why, which is not an answer field");
        refused("ask: [{ when: always, ui: { comment: { widget: wysiwyg } } }]", "ui widget wysiwyg is not one of");
        refused("ask: [{ when: always, ui: [comment] }]", "needs a mapping under human.ask[1].ui");
        refused("ask: [{ when: { output: { $ref: 'https://example.com/s.json' } } }]",
                "has an invalid human.ask[1].when.output: a schema refers only inside itself");
        refused("ask: [{ when: { output: { $schema: 'http://json-schema.org/draft-07/schema#' } } }]",
                "a schema uses https://json-schema.org/draft/2020-12/schema");
        refused("ask: [{ when: { output: [1] } }]", "a schema is a mapping");
        refused("ask: [{ when: always, answer: { properties: { a: { $ref: 'other.json' } } } }]",
                "a schema refers only inside itself");
    }

    @Test
    void aRuleThatCanNeverAskIsRefused() {
        refused("ask: [{ when: always }, { when: always }]",
                "has human.ask[2] (always), which can never ask, because human.ask[1] (always) asks first");
        refused("ask: [{ when: always }, { when: { output: {} } }]", "human.ask[2] (output), which can never ask");
        refused("ask: [{ when: failed }, { when: failed }]", "human.ask[2] (failed), which can never ask");
        refused("ask: [{ when: { tries: 2 } }, { when: { tries: 3, kinds: [semantic] } }]",
                "human.ask[2] (tries), which can never ask, because human.ask[1] (tries) asks first");

        assertThat(parse("ask: [{ when: { tries: 3 } }, { when: { tries: 2, kinds: [semantic] } }]").ask()).hasSize(2);
        assertThat(parse("ask: [{ when: { output: {} } }, { when: always }]").ask()).hasSize(2);
    }

    @Test
    void expiryAndRerunsAreChecked() {
        refused("ask: [{ when: always }]\nexpires: soon", "has 'soon' in human.expires; use a positive duration");
        refused("ask: [{ when: always }]\nexpires: 0s", "has '0s' in human.expires");
        refused("ask: [{ when: always }]\nexpires: -1h", "has '-1h' in human.expires");
        refused("ask: [{ when: always }]\nmax-reruns: -1", "has '-1' in human.max-reruns");
        refused("ask: [{ when: always }]\nnotify: [{ a: b }]", "in human.notify; use a name");
        assertThat(parse("ask: [{ when: always }]\nexpires: PT2H\nmax-reruns: 0\nnotify: solo").expires())
                .isEqualTo(Duration.ofHours(2));
        assertThat(parse("ask: [{ when: always }]\nnotify: solo").inboxes()).containsExactly("solo");
        assertThat(parse("ask: [{ when: ALWAYS }]").ask().getFirst().when()).isInstanceOf(AskCondition.Always.class);
    }

    private static HumanRules parse(String block) {
        return HumanBlock.parse(DESIGN, yaml(block));
    }

    private static void refused(String block, String message) {
        assertThatIllegalStateException().isThrownBy(() -> parse(block)).withMessageContaining(message);
    }

    private static Object yaml(String block) {
        Map<String, Object> parsed = new Yaml().load(block);
        return parsed;
    }

    private void write(String path, String text) throws IOException {
        Path file = this.classpath.resolve(path);
        Files.createDirectories(file.getParent());
        Files.writeString(file, text);
    }

    private static ClasspathAgentPackLoader loaderOver(Path root) throws IOException {
        ClassLoader onlyRoot = new URLClassLoader(new URL[] { root.toUri().toURL() }, null);
        return new ClasspathAgentPackLoader(new DefaultResourceLoader(onlyRoot));
    }
}
