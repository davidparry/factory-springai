package com.davidparry.factory.testsupport;

/**
 * A provider address on this machine that refuses every connection, so a test can run with a
 * provider down without a key or a request leaving the machine.
 */
public final class Unreachable {

    /** Port 1 on loopback: binding it takes root, so nothing a test or a developer runs listens there. */
    private static final String REFUSED = "http://127.0.0.1:1";

    private Unreachable() {
    }

    public static String baseUrl() {
        return REFUSED;
    }
}
