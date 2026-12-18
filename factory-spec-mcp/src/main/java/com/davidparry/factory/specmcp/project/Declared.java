package com.davidparry.factory.specmcp.project;

import java.util.List;
import java.util.Map;

/**
 * What a unit's build files declare: its dependencies, the modules it lists, the text build evidence is
 * searched in, the files that were read, which make up the project's fingerprint, whether the unit only
 * aggregates others and holds no code of its own, and the build properties a language version may be in.
 */
record Declared(List<Dependency> dependencies, List<String> modules, String buildText, List<String> files,
        boolean aggregator, Map<String, String> properties) {
}
