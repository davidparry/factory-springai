package com.davidparry.factory.adapter.redis;

import java.util.Objects;
import java.util.Properties;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.ApplicationListener;
import org.springframework.data.redis.connection.RedisConnection;
import org.springframework.data.redis.core.RedisCallback;
import org.springframework.data.redis.core.StringRedisTemplate;

/**
 * Warns once the application is ready if Redis says append-only persistence is off, since memory
 * kept there then survives a restart only as far as Redis's last snapshot, and not at all when
 * snapshots are off too. The check runs off the startup thread, and a Redis that will not say, as
 * some managed services will not, is left alone.
 */
public final class RedisPersistenceCheck implements ApplicationListener<ApplicationReadyEvent> {

    private static final Logger log = LoggerFactory.getLogger(RedisPersistenceCheck.class);

    private final StringRedisTemplate redis;

    public RedisPersistenceCheck(StringRedisTemplate redis) {
        this.redis = Objects.requireNonNull(redis, "redis");
    }

    @Override
    public void onApplicationEvent(ApplicationReadyEvent event) {
        Thread.ofVirtual().name("factory-redis-persistence-check").start(this::check);
    }

    /** Whether Redis said persistence is off, which is also logged as a warning. */
    boolean check() {
        try {
            Properties info = this.redis.execute((RedisCallback<Properties>) RedisPersistenceCheck::persistence);
            if (info != null && "0".equals(info.getProperty("aof_enabled"))) {
                log.warn("Redis reports append-only persistence off, so board, context and long-term memory kept "
                        + "there are lost when it restarts. Set appendonly yes, or use a Redis service that keeps "
                        + "its data.");
                return true;
            }
        }
        catch (RuntimeException ex) {
            log.debug("Could not tell whether Redis keeps its data across restarts", ex);
        }
        return false;
    }

    private static Properties persistence(RedisConnection connection) {
        return connection.serverCommands().info("persistence");
    }
}
