package com.davidparry.factory.adapter.redis;

import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.HashOperations;
import org.springframework.data.redis.core.StringRedisTemplate;
import tools.jackson.databind.json.JsonMapper;

import com.embabel.agent.core.Context;

import com.davidparry.factory.adapter.memory.ContextCodec;
import com.davidparry.factory.adapter.memory.ContextConflictException;
import com.davidparry.factory.adapter.memory.FactoryContext;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** The replies a template gives inside a pipeline or a transaction, where Redis answers nothing yet. */
class RedisContextsTest {

    private final StringRedisTemplate redis = mock(StringRedisTemplate.class);

    @SuppressWarnings("unchecked")
    private final HashOperations<String, Object, Object> hash = mock(HashOperations.class);

    private final RedisContexts contexts = new RedisContexts(this.redis, "factory",
            new ContextCodec(JsonMapper.builder().build()));

    @Test
    void aFactoryContextWhoseSaveRedisDoesNotConfirmIsAConflict() {
        assertThatThrownBy(() -> this.contexts.createWithId("ctx-1")).isInstanceOf(ContextConflictException.class);
        assertThatThrownBy(() -> this.contexts.save(new FactoryContext("ctx-1", 2, List.of())))
                .isInstanceOf(ContextConflictException.class);
    }

    @Test
    void anotherContextIsSavedAtVersionOneWhenRedisDoesNotSayWhichVersion() {
        Context plain = mock(Context.class);
        when(plain.getId()).thenReturn("ctx-1");
        when(plain.getObjects()).thenReturn(List.of());

        assertThat(this.contexts.save(plain)).isInstanceOfSatisfying(FactoryContext.class,
                saved -> assertThat(saved.version()).isEqualTo(1));
    }

    @Test
    void aContextMissingItsVersionOrItsObjectsIsNotFound() {
        doReturn(this.hash).when(this.redis).opsForHash();
        when(this.hash.multiGet(anyString(), anyCollection())).thenReturn(null);
        assertThat(this.contexts.findById("ctx-1")).isNull();

        when(this.hash.multiGet(anyString(), anyCollection())).thenReturn(Arrays.asList("3", null));
        assertThat(this.contexts.findById("ctx-1")).isNull();
    }
}
