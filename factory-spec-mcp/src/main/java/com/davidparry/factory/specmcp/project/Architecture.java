package com.davidparry.factory.specmcp.project;

import java.util.List;
import java.util.Optional;

/**
 * How code is organized in each language and test framework, read from {@code project/architecture.json}:
 * per language the conventions for where a type, a function or a method belongs, and the patterns whose
 * first group names a declaration in a language the server has no scanner for; per framework, keyed by its
 * id in {@code project/signatures.json}, the conventions for its layers and its tests. {@code forbidden}
 * lists the dependency rules production code keeps. {@code source_outline} reports these beside a unit's
 * code, so a reviewer measures new code against them.
 */
public record Architecture(List<Language> languages, List<Framework> frameworks, List<String> forbidden) {

    static final String RESOURCE = "/project/architecture.json";

    public Architecture {
        languages = Lists.of(languages);
        frameworks = Lists.of(frameworks);
        forbidden = Lists.of(forbidden);
    }

    /** The definitions the server was built with. */
    public static Architecture load() {
        return Resources.json(RESOURCE, Architecture.class);
    }

    /** The language with {@code id}. */
    public Optional<Language> language(String id) {
        return this.languages.stream().filter(language -> language.id().equals(id)).findFirst();
    }

    /** The framework with {@code id}. */
    public Optional<Framework> framework(String id) {
        return this.frameworks.stream().filter(framework -> framework.id().equals(id)).findFirst();
    }

    /**
     * One language: its conventions, and its declaration patterns, each a multi-line regular expression whose
     * first group is the name declared. Java has none, since {@link JavaOutline} reads it.
     */
    public record Language(String id, List<String> conventions, List<Declaration> declarations) {

        public Language {
            conventions = Lists.of(conventions);
            declarations = Lists.of(declarations);
        }
    }

    /** One declaration pattern: what it finds, {@code type}, {@code constructor} or {@code function}, and the pattern. */
    public record Declaration(String kind, String pattern) {
    }

    /** One framework, by its id in the signatures, and its conventions. */
    public record Framework(String id, List<String> conventions) {

        public Framework {
            conventions = Lists.of(conventions);
        }
    }
}
