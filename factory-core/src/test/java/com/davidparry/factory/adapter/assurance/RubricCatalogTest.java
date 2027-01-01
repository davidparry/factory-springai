package com.davidparry.factory.adapter.assurance;

import java.io.ByteArrayInputStream;
import java.net.MalformedURLException;
import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.core.io.support.ResourcePatternResolver;

import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.assurance.Rubric;

import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** The rubrics the packs declare, read from their directories. */
class RubricCatalogTest {

    private static final JsonMapper JSON = JsonMapper.builder().build();

    @Test
    void aRubricIsKeyedByTheDirectoryThatHoldsIt() throws MalformedURLException {
        RubricCatalog catalog = catalog(resource("agents/architecture.survey/rubric.json",
                "{\"by\":\"quality.judge\",\"threshold\":70,\"criteria\":[\"names only listed areas\"]}"));

        Rubric rubric = catalog.load().get(new AgentId("architecture.survey"));

        assertThat(rubric.by()).isEqualTo("quality.judge");
        assertThat(rubric.threshold()).isEqualTo(70);
        assertThat(rubric.criteria()).containsExactly("names only listed areas");
    }

    @Test
    void aRubricWithNoCriteriaFailsToLoad() throws MalformedURLException {
        RubricCatalog catalog = catalog(resource("agents/readiness/rubric.json",
                "{\"by\":\"quality.judge\",\"threshold\":75,\"criteria\":[]}"));

        assertThatThrownBy(catalog::load).isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("readiness");
    }

    @Test
    void aRubricThatCannotBeReadFailsToLoad() throws MalformedURLException {
        RubricCatalog catalog = catalog(resource("agents/readiness/rubric.json", "not json"));

        assertThatThrownBy(catalog::load).isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("cannot be read");
    }

    @Test
    void aRubricWithNoFileNameOrDirectoryFailsToLoad() throws Exception {
        Resource unnamed = new UrlResource(java.net.URI.create("file:/agents/readiness/rubric.json")) {
            @Override
            public String getFilename() {
                return null;
            }

            @Override
            public java.io.InputStream getInputStream() {
                return new ByteArrayInputStream(
                        "{\"by\":\"quality.judge\",\"threshold\":70,\"criteria\":[\"fits\"]}"
                                .getBytes(StandardCharsets.UTF_8));
            }
        };
        assertThatThrownBy(() -> catalog(unnamed).load()).isInstanceOf(RuntimeException.class);

        Resource lost = org.mockito.Mockito.mock(Resource.class);
        org.mockito.Mockito.when(lost.getFilename()).thenReturn("rubric.json");
        org.mockito.Mockito.when(lost.getURL()).thenThrow(new java.io.IOException("gone"));
        org.mockito.Mockito.when(lost.getInputStream()).thenReturn(new ByteArrayInputStream(
                "{\"by\":\"quality.judge\",\"threshold\":70,\"criteria\":[\"fits\"]}"
                        .getBytes(StandardCharsets.UTF_8)));
        assertThatThrownBy(() -> catalog(lost).load()).isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("no directory");

        ResourcePatternResolver broken = new ResourcePatternResolver() {
            @Override
            public Resource[] getResources(String pattern) throws java.io.IOException {
                throw new java.io.IOException("scan");
            }

            @Override
            public Resource getResource(String location) {
                return unnamed;
            }

            @Override
            public ClassLoader getClassLoader() {
                return RubricCatalogTest.class.getClassLoader();
            }
        };
        assertThatThrownBy(() -> new RubricCatalog(broken, JSON).load()).isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("cannot be scanned");
    }

    private static RubricCatalog catalog(Resource... resources) {
        ResourcePatternResolver resolver = new ResourcePatternResolver() {
            @Override
            public Resource[] getResources(String pattern) {
                return resources;
            }

            @Override
            public Resource getResource(String location) {
                return resources[0];
            }

            @Override
            public ClassLoader getClassLoader() {
                return RubricCatalogTest.class.getClassLoader();
            }
        };
        return new RubricCatalog(resolver, JSON);
    }

    private static Resource resource(String path, String body) throws MalformedURLException {
        return new UrlResource(java.net.URI.create("file:/" + path)) {
            @Override
            public java.io.InputStream getInputStream() {
                return new ByteArrayInputStream(body.getBytes(StandardCharsets.UTF_8));
            }
        };
    }
}
