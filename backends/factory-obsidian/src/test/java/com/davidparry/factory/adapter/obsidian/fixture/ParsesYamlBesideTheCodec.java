package com.davidparry.factory.adapter.obsidian.fixture;

import tools.jackson.dataformat.yaml.YAMLMapper;

/** A module class that reads a note's YAML properties itself instead of through the notes codec. */
public final class ParsesYamlBesideTheCodec {

    public YAMLMapper mapper() {
        return YAMLMapper.builder().build();
    }
}
