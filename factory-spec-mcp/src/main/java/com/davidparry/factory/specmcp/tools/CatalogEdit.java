package com.davidparry.factory.specmcp.tools;

import java.util.SortedSet;
import java.util.TreeSet;

import com.davidparry.factory.specmcp.catalog.Requirement;
import com.davidparry.factory.specmcp.catalog.Spec;
import com.davidparry.factory.specmcp.catalog.SpecCatalog;
import com.davidparry.factory.specmcp.rules.Asks;

/**
 * One mutation's view of the catalog. Every requirement written through it lands in the file that declares
 * it, the merged view follows in the same move, and the files touched are remembered, so the write at the
 * end covers exactly what changed and nothing keeps two copies in step by hand.
 */
final class CatalogEdit {

    private final SpecCatalog catalog;

    private final Spec merged;

    private final SortedSet<String> touched = new TreeSet<>();

    CatalogEdit(SpecCatalog catalog) {
        this.catalog = catalog.copy();
        this.merged = this.catalog.merged();
    }

    SpecCatalog catalog() {
        return this.catalog;
    }

    Spec merged() {
        return this.merged;
    }

    /** The catalog files this edit changed, in path order. */
    SortedSet<String> touched() {
        return this.touched;
    }

    /** The requirement {@code id} as it now stands, or null. */
    Requirement get(String id) {
        return this.merged.requirements.stream().filter(r -> r.id.equals(id)).findFirst().orElse(null);
    }

    /** A copy of the requirement {@code id}, refused when there is none. */
    Requirement require(String id) {
        Requirement requirement = get(id);
        if (requirement == null) {
            throw SpecWrites.unknownId(id);
        }
        return requirement.copy();
    }

    /** The catalog file declaring {@code id}, which the caller has found in the merged view. */
    String fileOf(String id) {
        return this.catalog.sourceOf(id).orElseThrow();
    }

    /** Write a requirement already in the catalog back into its file. Returns the file. */
    String put(Requirement requirement) {
        String file = fileOf(requirement.id);
        Spec spec = this.catalog.file(file).orElseThrow().spec();
        spec.requirements.replaceAll(r -> r.id.equals(requirement.id) ? requirement.copy() : r);
        replace(this.merged, requirement);
        this.touched.add(file);
        return file;
    }

    /** Add a new requirement to {@code file}, which is one of the catalog's files. */
    void insert(String file, Requirement requirement) {
        this.catalog.file(file).orElseThrow().spec().requirements.add(requirement.copy());
        this.merged.requirements.add(requirement.copy());
        this.touched.add(file);
    }

    /** Take the requirement {@code id} out of the catalog. */
    void remove(String id) {
        String file = fileOf(id);
        this.catalog.file(file).orElseThrow().spec().requirements.removeIf(r -> r.id.equals(id));
        this.merged.requirements.removeIf(r -> r.id.equals(id));
        this.touched.add(file);
    }

    /** The acceptance of {@code id} falls away, when it is still in the catalog. */
    void clearAcceptance(String id) {
        Requirement child = get(id);
        if (child != null) {
            Requirement cleared = child.copy();
            cleared.acceptance = null;
            put(cleared);
        }
    }

    /** Re-derive the ask {@code askId} from its children as they now stand, in the file it lives in. */
    Asks.Readiness settleAsk(String askId) {
        Requirement ask = require(askId);
        Asks.Readiness readiness = Asks.settle(ask, this.merged);
        put(ask);
        return readiness;
    }

    /** {@code requirement} in place of the entry with its id, or added when there is none. */
    static void replace(Spec spec, Requirement requirement) {
        for (int i = 0; i < spec.requirements.size(); i++) {
            if (spec.requirements.get(i).id.equals(requirement.id)) {
                spec.requirements.set(i, requirement.copy());
                return;
            }
        }
        spec.requirements.add(requirement.copy());
    }
}
