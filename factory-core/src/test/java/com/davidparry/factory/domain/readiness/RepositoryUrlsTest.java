package com.davidparry.factory.domain.readiness;

import java.time.Clock;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.adapter.memory.InMemoryMemoryStore;
import com.davidparry.factory.domain.memory.BoardView;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.testsupport.JsonFixtures;

import static org.assertj.core.api.Assertions.assertThat;

class RepositoryUrlsTest {

    private static final WorkId WORK = new WorkId("REQ-1");

    @Test
    void aPublicHttpsUrlIsKeptOnceAndAGitSuffixIsTheSameRepository() {
        assertThat(RepositoryUrls.find("""
                See https://github.com/davidparry/petstore-factory.git, and again
                https://github.com/davidparry/petstore-factory/ plus https://example.com/acme/widget.
                """)).containsExactly(
                new RepositoryUrls.Found("https://github.com/davidparry/petstore-factory", "petstore-factory"),
                new RepositoryUrls.Found("https://example.com/acme/widget", "widget"));
    }

    @Test
    void sshHttpCredentialsQueriesAndBrokenHostsAreNotRepositories() {
        assertThat(RepositoryUrls.find(null)).isEmpty();
        assertThat(RepositoryUrls.find("  ")).isEmpty();
        assertThat(RepositoryUrls.find("hello")).isEmpty();
        assertThat(RepositoryUrls.find("https://example.com:notaport/acme/widget")).isEmpty();
        assertThat(RepositoryUrls.find("""
                ssh://git@github.com/davidparry/petstore-factory
                http://github.com/davidparry/petstore-factory
                https://user:secret@github.com/davidparry/petstore-factory
                https://github.com/davidparry/petstore-factory?ref=main
                https://github.com/davidparry/petstore-factory#readme
                https://github.com/davidparry
                https://github.com/davidparry/petstore-factory/tree
                https://github.com/bad$name/repo
                https://github.com/acme/.git
                https://-bad.com/acme/widget
                https://.bad.com/acme/widget
                not a url
                https://api.chucknorris.io/jokes/random
                https://API.example.com/acme/widget
                https://api/acme/widget
                """)).isEmpty();
    }

    @Test
    void anAnswerCanNameARepositoryTheRequirementsLeftOut() {
        InMemoryMemoryStore memory = new InMemoryMemoryStore(Clock.systemUTC());
        memory.append(WORK, memory.head(WORK), Producer.source("requirements-fetcher"),
                List.of(JsonFixtures.codec().entry(MemoryId.REQUIREMENTS, "AC-1: Refunds are audited.")));
        memory.append(WORK, memory.head(WORK), Producer.human(),
                List.of(JsonFixtures.codec().entry(MemoryId.PRIOR_QA, "Use https://github.com/davidparry/petstore-factory.")));
        memory.append(WORK, memory.head(WORK), Producer.human(), List.of(JsonFixtures.codec()
                .entry(MemoryId.PRIOR_QA, "Again https://github.com/davidparry/petstore-factory")));

        assertThat(RepositoryUrls.in(new BoardView(memory, JsonFixtures.codec(), WORK))).containsExactly(
                new RepositoryUrls.Found("https://github.com/davidparry/petstore-factory", "petstore-factory"));
    }

    @Test
    void anApiUrlInTheStoryIsNotARepositoryAndAnAnswerNamesTheCheckout() {
        assertThat(RepositoryUrls.find(
                "retrieves a random joke from https://api.chucknorris.io/jokes/random, and returns JSON."))
                .isEmpty();

        InMemoryMemoryStore memory = new InMemoryMemoryStore(Clock.systemUTC());
        memory.append(WORK, memory.head(WORK), Producer.source("requirements-fetcher"), List.of(JsonFixtures.codec()
                .entry(MemoryId.REQUIREMENTS, "A joke from https://api.chucknorris.io/jokes/random.")));
        memory.append(WORK, memory.head(WORK), Producer.human(), List.of(JsonFixtures.codec()
                .entry(MemoryId.PRIOR_QA, "https://github.com/davidparry/petstore-factory.git")));

        assertThat(RepositoryUrls.in(new BoardView(memory, JsonFixtures.codec(), WORK))).containsExactly(
                new RepositoryUrls.Found("https://github.com/davidparry/petstore-factory", "petstore-factory"));

        memory.append(WORK, memory.head(WORK), Producer.human(),
                List.of(JsonFixtures.codec().entry(MemoryId.PRIOR_QA, "its public")));

        assertThat(RepositoryUrls.in(new BoardView(memory, JsonFixtures.codec(), WORK))).isEmpty();
    }

    @Test
    void onlyTheLatestAnswerIsSearchedForAGitUrl() {
        InMemoryMemoryStore memory = new InMemoryMemoryStore(Clock.systemUTC());
        memory.append(WORK, memory.head(WORK), Producer.source("requirements-fetcher"), List.of(JsonFixtures.codec()
                .entry(MemoryId.REQUIREMENTS, "A joke from https://api.chucknorris.io/jokes/random. "
                        + "Repository: https://github.com/davidparry/petstore-factory")));
        memory.append(WORK, memory.head(WORK), Producer.human(), List.of(JsonFixtures.codec()
                .entry(MemoryId.PRIOR_QA, "https://example.com/acme/widget.git")));
        memory.append(WORK, memory.head(WORK), Producer.human(),
                List.of(JsonFixtures.codec().entry(MemoryId.PRIOR_QA, "its public")));

        assertThat(RepositoryUrls.in(new BoardView(memory, JsonFixtures.codec(), WORK))).containsExactly(
                new RepositoryUrls.Found("https://github.com/davidparry/petstore-factory", "petstore-factory"));

        memory.append(WORK, memory.head(WORK), Producer.human(), List.of(JsonFixtures.codec()
                .entry(MemoryId.PRIOR_QA, "https://github.com/acme/widget.git")));

        assertThat(RepositoryUrls.in(new BoardView(memory, JsonFixtures.codec(), WORK))).containsExactly(
                new RepositoryUrls.Found("https://github.com/acme/widget", "widget"));
    }

    @Test
    void aRepositoryWrittenInTheRequirementsIsFoundWhenNoAnswerNamesOne() {
        InMemoryMemoryStore memory = new InMemoryMemoryStore(Clock.systemUTC());
        memory.append(WORK, memory.head(WORK), Producer.source("requirements-fetcher"), List.of(JsonFixtures.codec()
                .entry(MemoryId.REQUIREMENTS, "Repository: https://github.com/davidparry/petstore-factory")));

        assertThat(RepositoryUrls.in(new BoardView(memory, JsonFixtures.codec(), WORK))).containsExactly(
                new RepositoryUrls.Found("https://github.com/davidparry/petstore-factory", "petstore-factory"));
    }

    @Test
    void aTokenThatIsNotAUriIsPassedOver() {
        assertThat(RepositoryUrls.find("Clone https://[bad then https://github.com/acme/widget"))
                .containsExactly(new RepositoryUrls.Found("https://github.com/acme/widget", "widget"));
    }

    @Test
    void anAddressLiteralIsNotAHostTheFactoryChecksOut() {
        assertThat(RepositoryUrls.find("Clone https://[2001:db8::1]/acme/widget")).isEmpty();
    }

    @Test
    void anEmptyBoardNamesNoRepository() {
        InMemoryMemoryStore memory = new InMemoryMemoryStore(Clock.systemUTC());

        assertThat(RepositoryUrls.in(new BoardView(memory, JsonFixtures.codec(), WORK))).isEmpty();
    }
}
