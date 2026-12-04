package com.davidparry.factory.adapter.pass;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.net.URI;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.springframework.core.io.AbstractResource;
import org.springframework.core.io.DescriptiveResource;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.ResourcePatternResolver;

import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.ModelRole;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Loading the packs from what a classpath holds, here an in-memory one, and the packs startup refuses. */
class AgentPacksTest {

    private static final String PACK = """
            ---
            id: billing.review
            model-role: decision
            scope: billing
            tools: [glossary]
            ---
            Review the billing design.
            """;

    @Test
    void aPackIsReadFromItsManifestAndItsPromptIsThere() {
        AgentPacks packs = AgentPacks.load(new Classpath().pack("billing", PACK).prompt("billing.review"));

        AgentPack pack = packs.pack(new AgentId("billing.review"));
        assertThat(pack.role()).isEqualTo(ModelRole.DECISION);
        assertThat(pack.scope()).isEqualTo("billing");
        assertThat(pack.tools()).containsExactly("glossary");
        assertThat(pack.directory()).isEqualTo("agents/billing/");
        assertThat(pack.systemTemplate()).isEmpty();
        assertThat(packs.all()).containsExactly(pack);
        assertThatIllegalStateException().isThrownBy(() -> packs.pack(new AgentId("billing.audit")))
                .withMessage("No agent pack has the id billing.audit");
    }

    @Test
    void aSystemTemplateBesideThePromptIsThePacksSystemPrompt() {
        AgentPacks packs = AgentPacks.load(
                new Classpath().pack("billing", PACK).prompt("billing.review").prompt("billing.review.system"));

        AgentPack pack = packs.pack(new AgentId("billing.review"));
        assertThat(pack.systemPrompt()).isTrue();
        assertThat(pack.systemTemplate()).contains("billing.review.system");
        assertThat(pack.template()).isEqualTo("billing.review");
    }

    @Test
    void aClasspathWithoutPacksOrWithTwoOfOneIdFailsStartup() {
        assertThatIllegalStateException().isThrownBy(() -> AgentPacks.load(new Classpath()))
                .withMessage("No agent packs found on the classpath at agents/*/agent.md");
        assertThatIllegalStateException()
                .isThrownBy(() -> AgentPacks.load(
                        new Classpath().pack("billing", PACK).pack("billing-copy", PACK).prompt("billing.review")))
                .withMessage("Two agent packs have the id billing.review");
    }

    @Test
    void aPackNeedsAnIdARoleAndAPrompt() {
        assertThatIllegalStateException().isThrownBy(() -> load("---\nmodel-role: design\n---\nBody."))
                .withMessage("agents/billing/agent.md needs an id");
        assertThatIllegalStateException().isThrownBy(() -> load("---\nid: ' '\nmodel-role: design\n---\nBody."))
                .withMessage("agents/billing/agent.md needs an id");
        assertThatIllegalStateException().isThrownBy(() -> load("---\nid: billing.review\n---\nBody."))
                .withMessage("agents/billing/agent.md needs a model-role: design or decision");
        assertThatIllegalStateException().isThrownBy(() -> load("Only a body."))
                .withMessage("agents/billing/agent.md has no front matter");
        assertThatIllegalStateException()
                .isThrownBy(() -> AgentPacks.load(new Classpath().pack("billing", PACK)))
                .withMessage("agents/billing/agent.md has no prompt at prompts/billing.review.jinja");
    }

    @Test
    void frontMatterNothingReadsOrOfTheWrongShapeIsRefusedByName() {
        assertThatIllegalStateException()
                .isThrownBy(() -> load("---\nid: billing.review\nmodel-role: design\ncolour: blue\n---\nBody."))
                .withMessage("agents/billing/agent.md: the front matter has unknown keys [colour]; use id, "
                        + "model-role, scope, tools, tool-minimums or long-term");
        assertThatIllegalStateException()
                .isThrownBy(() -> load("---\nid: billing.review\nmodel-role: design\n"
                        + "long-term: {topic: billing, colour: blue}\n---\nBody."))
                .withMessage("agents/billing/agent.md: long-term has unknown keys [colour]; use topic, "
                        + "min-confidence, min-importance, eager or search-tool");
        assertThatIllegalStateException()
                .isThrownBy(() -> load("---\nid: billing.review\nmodel-role: design\nlong-term: billing\n---\nBody."))
                .withMessage("agents/billing/agent.md: long-term needs a mapping");
        assertThatIllegalStateException().isThrownBy(() -> load("---\nid: billing.review\nmodel-role: writer\n---\nBody."))
                .withMessage("agents/billing/agent.md: model-role is 'writer'; use one of design or decision");
    }

    @Test
    void aPackOutsideAnAgentsFolderIsNamedByWhereItIs() {
        Classpath elsewhere = new Classpath().prompt("billing.review");
        elsewhere.manifests.put("billing", new Manifest(PACK, "file:/packs/billing/agent.md"));
        Classpath nowhere = new Classpath().prompt("billing.review");
        nowhere.manifests.put("billing", new Manifest(PACK, null));

        assertThat(AgentPacks.load(elsewhere).pack(new AgentId("billing.review")).directory())
                .isEqualTo("file:/packs/billing/");
        assertThat(AgentPacks.load(nowhere).pack(new AgentId("billing.review")).directory())
                .isEqualTo("Manifest [inline]");
    }

    @Test
    void aClasspathThatCannotBeReadFailsStartup() {
        Classpath unreadable = new Classpath().prompt("billing.review");
        unreadable.manifests.put("billing", new Manifest(null, "file:/packs/agents/billing/agent.md"));

        assertThatThrownBy(() -> AgentPacks.load(unreadable)).isInstanceOf(UncheckedIOException.class)
                .hasMessage("Cannot read agents/billing/agent.md");

        Classpath unlisted = new Classpath() {
            @Override
            public Resource[] getResources(String locationPattern) throws IOException {
                throw new IOException("jar closed");
            }
        };
        assertThatThrownBy(() -> AgentPacks.load(unlisted)).isInstanceOf(UncheckedIOException.class)
                .hasMessage("Cannot list the agent packs");
    }

    private static AgentPacks load(String manifest) {
        return AgentPacks.load(new Classpath().pack("billing", manifest).prompt("billing.review"));
    }

    /** A classpath of manifests under {@code agents/<folder>/agent.md} and the prompt templates it has. */
    private static class Classpath implements ResourcePatternResolver {

        final Map<String, Manifest> manifests = new LinkedHashMap<>();

        private final Set<String> prompts = new HashSet<>();

        Classpath pack(String folder, String text) {
            this.manifests.put(folder, new Manifest(text, "file:/packs/agents/" + folder + "/agent.md"));
            return this;
        }

        Classpath prompt(String id) {
            this.prompts.add("classpath:prompts/" + id + ".jinja");
            return this;
        }

        @Override
        public Resource[] getResources(String locationPattern) throws IOException {
            assertThat(locationPattern).isEqualTo("classpath*:agents/*/agent.md");
            return this.manifests.values().toArray(Resource[]::new);
        }

        @Override
        public Resource getResource(String location) {
            return this.prompts.contains(location) ? new Manifest("", "file:/packs/" + location)
                    : new DescriptiveResource(location);
        }

        @Override
        public ClassLoader getClassLoader() {
            return getClass().getClassLoader();
        }
    }

    /** A manifest's text, unreadable when null, at {@code url}, or at none when that is null. */
    private static final class Manifest extends AbstractResource {

        private final String text;

        private final String url;

        Manifest(String text, String url) {
            this.text = text;
            this.url = url;
        }

        @Override
        public boolean exists() {
            return true;
        }

        @Override
        public URL getURL() throws IOException {
            if (this.url == null) {
                throw new IOException("No URL");
            }
            return URI.create(this.url).toURL();
        }

        @Override
        public InputStream getInputStream() throws IOException {
            if (this.text == null) {
                throw new IOException("Unreadable");
            }
            return new ByteArrayInputStream(this.text.getBytes(StandardCharsets.UTF_8));
        }

        @Override
        public String getDescription() {
            return "Manifest [inline]";
        }
    }
}
