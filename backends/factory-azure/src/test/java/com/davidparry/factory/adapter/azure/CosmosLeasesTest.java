package com.davidparry.factory.adapter.azure;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.azure.cosmos.CosmosException;
import com.azure.cosmos.models.CosmosItemRequestOptions;
import com.azure.cosmos.models.PartitionKey;

import com.davidparry.factory.adapter.azure.CosmosMemoryContainers.Stored;
import com.davidparry.factory.domain.memory.ContextId;

import static com.davidparry.factory.adapter.azure.CosmosMocks.error;
import static com.davidparry.factory.adapter.azure.CosmosMocks.reads;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNoException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;

class CosmosLeasesTest {

    private static final ContextId BILLING = new ContextId("product:billing");

    private static final Instant NOW = Instant.parse("2026-10-01T00:00:00Z");

    private final CosmosMocks cosmos = new CosmosMocks();

    private final CosmosLeases leases = new CosmosLeases(this.cosmos.containers, Clock.fixed(NOW, ZoneOffset.UTC));

    @Test
    void aLeaseAnotherInstanceCreatedFirstIsLost() {
        reads(this.cosmos.locks, "lease", (Stored) null);
        given(this.cosmos.locks.createItem(anyMap(), any(PartitionKey.class), any(CosmosItemRequestOptions.class)))
                .willThrow(error(409));

        assertThat(this.leases.take(BILLING, "instance-a", NOW, NOW.plusSeconds(30))).isFalse();
    }

    @Test
    void aLeaseChangedOrRemovedSinceItWasReadIsLost() {
        reads(this.cosmos.locks, "lease", lease("instance-b", NOW.minusSeconds(1)));
        given(this.cosmos.locks.replaceItem(anyMap(), eq("lease"), any(PartitionKey.class),
                any(CosmosItemRequestOptions.class))).willThrow(error(412));

        assertThat(this.leases.take(BILLING, "instance-a", NOW, NOW.plusSeconds(30))).as("taken over meanwhile")
                .isFalse();

        reads(this.cosmos.locks, "lease", lease("instance-a", NOW.plusSeconds(5)));
        given(this.cosmos.locks.replaceItem(anyMap(), eq("lease"), any(PartitionKey.class),
                any(CosmosItemRequestOptions.class))).willThrow(error(404));
        given(this.cosmos.locks.deleteItem(eq("lease"), any(PartitionKey.class), any(CosmosItemRequestOptions.class)))
                .willThrow(error(412));

        assertThat(this.leases.renew(BILLING, "instance-a", NOW.plusSeconds(30))).as("removed meanwhile").isFalse();
        assertThatNoException().as("a release that lost the lease has nothing left to release")
                .isThrownBy(() -> this.leases.release(BILLING, "instance-a"));
    }

    @Test
    void anyOtherFailureIsThrown() {
        CosmosException unavailable = error(503);
        reads(this.cosmos.locks, "lease", (Stored) null);
        given(this.cosmos.locks.createItem(anyMap(), any(PartitionKey.class), any(CosmosItemRequestOptions.class)))
                .willThrow(unavailable);

        assertThatThrownBy(() -> this.leases.take(BILLING, "instance-a", NOW, NOW.plusSeconds(30)))
                .isSameAs(unavailable);

        reads(this.cosmos.locks, "lease", lease("instance-a", NOW.plusSeconds(5)));
        given(this.cosmos.locks.replaceItem(anyMap(), eq("lease"), any(PartitionKey.class),
                any(CosmosItemRequestOptions.class))).willThrow(unavailable);
        given(this.cosmos.locks.deleteItem(eq("lease"), any(PartitionKey.class), any(CosmosItemRequestOptions.class)))
                .willThrow(unavailable);

        assertThatThrownBy(() -> this.leases.renew(BILLING, "instance-a", NOW.plusSeconds(30))).isSameAs(unavailable);
        assertThatThrownBy(() -> this.leases.release(BILLING, "instance-a")).isSameAs(unavailable);
    }

    private static Stored lease(String owner, Instant expiresAt) {
        return CosmosMocks.stored(Map.of("id", "lease", "context", BILLING.value(), "kind", "lease", "owner", owner,
                "expiresAt", expiresAt.toEpochMilli(), "ttl", 31L), "etag-1");
    }
}
