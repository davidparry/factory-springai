package com.davidparry.factory.adapter.redis;

import java.time.Duration;

import org.springframework.data.redis.connection.RedisStandaloneConfiguration;
import org.springframework.data.redis.connection.lettuce.LettuceClientConfiguration;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.data.redis.core.RedisCallback;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.testcontainers.containers.GenericContainer;

import com.davidparry.factory.testsupport.TestImages;

/**
 * One Redis for every test in the module, or Valkey with {@code -Dredis.server=valkey}; a test that
 * needs it empty flushes it first.
 */
final class RedisServer {

    private static final int PORT = 6379;

    private static final GenericContainer<?> REDIS = new GenericContainer<>(TestImages.redisServer())
            .withExposedPorts(PORT);

    private static final LettuceConnectionFactory CONNECTIONS;

    private static final StringRedisTemplate TEMPLATE;

    static {
        REDIS.start();
        CONNECTIONS = connect(host(), port(), Duration.ofSeconds(10));
        TEMPLATE = new StringRedisTemplate(CONNECTIONS);
    }

    private RedisServer() {
    }

    static String host() {
        return REDIS.getHost();
    }

    static int port() {
        return REDIS.getMappedPort(PORT);
    }

    static LettuceConnectionFactory connections() {
        return CONNECTIONS;
    }

    static StringRedisTemplate template() {
        return TEMPLATE;
    }

    static void flush() {
        TEMPLATE.execute((RedisCallback<Void>) connection -> {
            connection.serverCommands().flushDb();
            return null;
        });
    }

    static void config(String name, String value) {
        TEMPLATE.execute((RedisCallback<Void>) connection -> {
            connection.serverCommands().setConfig(name, value);
            return null;
        });
    }

    /** Connections to a port nothing listens on; the caller destroys them. */
    static LettuceConnectionFactory unreachable() {
        return connect("localhost", 1, Duration.ofSeconds(1));
    }

    private static LettuceConnectionFactory connect(String host, int port, Duration timeout) {
        LettuceConnectionFactory connections = new LettuceConnectionFactory(new RedisStandaloneConfiguration(host, port),
                LettuceClientConfiguration.builder().commandTimeout(timeout).build());
        connections.afterPropertiesSet();
        connections.start();
        return connections;
    }
}
