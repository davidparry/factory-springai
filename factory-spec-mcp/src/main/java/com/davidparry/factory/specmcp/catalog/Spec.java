package com.davidparry.factory.specmcp.catalog;

import java.util.ArrayList;
import java.util.List;

/**
 * One spec document. The root, {@code requirements/requirements.json}, names the project and may include
 * child documents of the same shape, each path relative to the directory of the document declaring it.
 */
public final class Spec {

    public String project = "";

    public String description;

    public List<String> includes = new ArrayList<>();

    public List<Requirement> requirements = new ArrayList<>();

    /** A copy that shares nothing with this one. */
    public Spec copy() {
        Spec copy = new Spec();
        copy.project = this.project;
        copy.description = this.description;
        copy.includes = new ArrayList<>(this.includes);
        copy.requirements = new ArrayList<>(this.requirements.stream().map(Requirement::copy).toList());
        return copy;
    }
}
