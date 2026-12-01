package com.davidparry.factory.testsupport;

import java.util.ArrayList;
import java.util.List;

import org.springframework.ai.tool.annotation.Tool;

/** A one-method tool used to prove that agents only receive the tools on their spec. */
public class LookupTool {

    private final List<String> ids = new ArrayList<>();

    @Tool(description = "Look up a stored memory entry by id")
    public String lookup(String id) {
        this.ids.add(id);
        return "missing:" + id;
    }

    public List<String> ids() {
        return List.copyOf(this.ids);
    }
}
