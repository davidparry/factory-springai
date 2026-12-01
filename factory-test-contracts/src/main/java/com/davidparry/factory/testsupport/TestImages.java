package com.davidparry.factory.testsupport;

import java.util.Locale;

import org.testcontainers.utility.DockerImageName;

/**
 * Every container image used by the test suites, pinned in one place. A test starts its container
 * from one of these constants, or from {@link #redisServer()} when it needs Redis, and
 * {@code TestCodeArchitecture} fails a module whose tests name an image anywhere else.
 *
 * <p>Pinning matters more than usual here: a floating tag turns an unrelated upstream release into
 * a red build on an unrelated pull request. Floci's AWS and GCP emulators publish nightly tags
 * rather than releases, and a tag can be pushed again, so they are pinned by the digest of the
 * multi-platform index.
 *
 * <p>Tests that need a Redis server take {@link #redisServer()}: Redis 8 by default, Valkey with
 * {@code -Dredis.server=valkey}, and Redis 7.0, the older engine managed Redis on GCP, Azure, and AWS
 * still serves, with
 * {@code -Dredis.server=redis-7.0}. CI runs the Redis module on all three, the {@code obsidian} E2E
 * stack on Valkey, the {@code cloudfoundry} E2E stack on Redis 7.0, and everything else on Redis 8.
 */
public final class TestImages {

    /** {@code floci/floci:nightly-10262026}, for linux/amd64 and linux/arm64. */
    public static final DockerImageName FLOCI_AWS = DockerImageName
            .parse("floci/floci@sha256:62bf4e3066e91e3ae18c3e9c1a0a89f0c4ea3a20c37aa900f588fb0991316abd");

    /** {@code floci/floci-gcp:nightly-10262026}, for linux/amd64 and linux/arm64. */
    public static final DockerImageName FLOCI_GCP = DockerImageName
            .parse("floci/floci-gcp@sha256:a5db920458df6438681e40eaafa2bea569ef98d7d222edb9b98e32a4974b6743");

    /** Serves Cosmos DB's SQL API, with transactional batch and patch, natively on Linux and ARM. */
    public static final DockerImageName FLOCI_AZURE = DockerImageName.parse("floci/floci-az:0.17.0");

    public static final DockerImageName PROMETHEUS = DockerImageName.parse("prom/prometheus:v3.15.1");

    public static final DockerImageName ALERTMANAGER = DockerImageName.parse("prom/alertmanager:v0.34.1");

    public static final DockerImageName WIREMOCK = DockerImageName.parse("wiremock/wiremock:4.0.0-beta.41");

    public static final DockerImageName POSTGRES = DockerImageName.parse("postgres:18.1");

    /**
     * The JVM build of the Apache image. Its GraalVM build, apache/kafka-native, segfaulted while
     * starting on GitHub's x86 runners. Start it with {@code withStartupAttempts(2)}: Testcontainers
     * runs its start script as soon as the file appears, which fails with "Text file busy" when the
     * copy has not finished.
     */
    public static final DockerImageName KAFKA = DockerImageName.parse("apache/kafka:4.2.0");

    /** 8.4 or later, whose conditional SET and DELEX let Spring Integration's locks skip their Lua fallback. */
    public static final DockerImageName REDIS = DockerImageName.parse("redis:8.6.0-alpine");

    /**
     * Redis 7.0, which managed Redis on GCP, Azure, and AWS still serves. It lacks the conditional SET
     * and DELEX, so Spring Integration's locks use their Lua scripts on it. Azure Cache can still be
     * 6, which these suites do not run.
     */
    public static final DockerImageName REDIS_7_0 = DockerImageName.parse("redis:7.0.15-alpine");

    /**
     * The BSD-licensed fork of Redis, which the Redis module also runs on. 9.2 answers the conditional
     * SET and DELEX as Redis does, so Spring Integration's locks take the same path on both servers. A
     * server without them makes the locks log "CAS/CAD for value operations not supported, falling
     * back to Lua script" and use their Lua scripts instead.
     */
    public static final DockerImageName VALKEY = DockerImageName.parse("valkey/valkey:9.2.0-alpine");

    /** Run it with {@code withReplicaSet()}: transactions need a replica set. */
    public static final DockerImageName MONGODB = DockerImageName.parse("mongo:8.2.2");

    private TestImages() {
    }

    /**
     * The server the Redis tests run on: {@link #REDIS}, {@link #VALKEY} with
     * {@code -Dredis.server=valkey}, or {@link #REDIS_7_0} with {@code -Dredis.server=redis-7.0}.
     *
     * @throws IllegalArgumentException for any other value, so a typo cannot quietly test Redis
     */
    public static DockerImageName redisServer() {
        String server = System.getProperty("redis.server", "redis");
        return switch (server.strip().toLowerCase(Locale.ROOT)) {
            case "redis" -> REDIS;
            case "valkey" -> VALKEY;
            case "redis-7.0" -> REDIS_7_0;
            default -> throw new IllegalArgumentException(
                    "-Dredis.server is '" + server + "'; it is redis, valkey or redis-7.0");
        };
    }
}
