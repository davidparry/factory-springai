package com.davidparry.factory.golden;

import java.util.List;

import tools.jackson.databind.json.JsonMapper;

import com.davidparry.factory.adapter.agent.GoldenSet;
import com.davidparry.factory.domain.readiness.GoldenCase;
import com.davidparry.factory.testsupport.JsonFixtures;

/** Golden cases for tests: the readiness cases {@link GoldenSet} ships, and the broken ones only tests hold. */
public final class GoldenCases {

    private static final JsonMapper JSON = JsonFixtures.MAPPER;

    private GoldenCases() {
    }

    public static List<GoldenCase> readiness() {
        return GoldenSet.readiness(JSON);
    }

    public static GoldenCase readyCited() {
        return load("golden/readiness/ready-cited.json");
    }

    public static GoldenCase load(String resource) {
        return GoldenSet.load(JSON, resource);
    }
}
