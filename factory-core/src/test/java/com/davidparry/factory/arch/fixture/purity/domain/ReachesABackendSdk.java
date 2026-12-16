package com.davidparry.factory.arch.fixture.purity.domain;

import tools.jackson.dataformat.yaml.YAMLMapper;

/** A domain class that parses YAML itself, so it would run only where that SDK is packaged. */
public final class ReachesABackendSdk {

    public Object read(String yaml) {
        return YAMLMapper.builder().build().readTree(yaml);
    }
}
