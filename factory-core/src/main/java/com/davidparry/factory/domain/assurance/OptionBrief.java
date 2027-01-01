package com.davidparry.factory.domain.assurance;

import java.util.ArrayList;
import java.util.List;

/** The alternatives the architecture reviewer scores in one call. */
public record OptionBrief(String text) {

    public String render() {
        return this.text;
    }

    /** The option ids a compared draft lists, each as a heading {@code Option <id>}. */
    public List<String> optionIds() {
        return idsIn(this.text);
    }

    /** The option ids {@code compared} lists, in the order they appear. */
    public static List<String> idsIn(String compared) {
        List<String> ids = new ArrayList<>();
        if (compared == null) {
            return ids;
        }
        for (String line : compared.split("\n")) {
            if (line.startsWith("Option ") && line.contains(" (id |")) {
                ids.add(line.substring("Option ".length(), line.indexOf(" (id |")).strip());
            }
        }
        return List.copyOf(ids);
    }
}
