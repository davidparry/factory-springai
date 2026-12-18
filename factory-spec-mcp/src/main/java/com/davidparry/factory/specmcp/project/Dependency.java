package com.davidparry.factory.specmcp.project;

/**
 * One dependency a unit declares: its coordinate ({@code group:artifact} on the JVM, the package name
 * elsewhere), its scope or configuration, its version when the declaration gives one, and what manages it
 * otherwise. A Maven parent and an imported BOM are dependencies too, of scope {@code parent} and
 * {@code import}, since they are what a platform is recognized by.
 */
record Dependency(String coordinate, String scope, String version, String via) {

    /** Whether {@code pattern} names this dependency: a coordinate, or a group ending {@code :*}. */
    boolean matches(String pattern) {
        return pattern.endsWith(":*") ? this.coordinate.startsWith(pattern.substring(0, pattern.length() - 1))
                : this.coordinate.equalsIgnoreCase(pattern);
    }

    /** The dependency as evidence reads it, such as {@code org.junit.jupiter:junit-jupiter (test) 5.10.0}. */
    String evidence() {
        StringBuilder text = new StringBuilder(this.coordinate);
        if (this.scope != null) {
            text.append(" (").append(this.scope).append(')');
        }
        if (this.version != null) {
            text.append(' ').append(this.version);
        }
        if (this.via != null) {
            text.append(", ").append(this.via);
        }
        return text.toString();
    }
}
