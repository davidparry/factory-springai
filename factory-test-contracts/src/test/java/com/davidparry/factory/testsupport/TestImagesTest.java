package com.davidparry.factory.testsupport;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.testcontainers.utility.DockerImageName;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class TestImagesTest {

    @Test
    void everyImageIsPinnedToATagOrADigest() throws IllegalAccessException {
        assertThat(images()).isNotEmpty().allSatisfy(image -> assertThat(image.getVersionPart())
                .as(image.asCanonicalNameString()).isNotBlank().isNotEqualTo("latest"));
    }

    @Test
    void flocisNightlyImagesArePinnedByDigestBecauseTheirTagsCanBePushedAgain() {
        assertThat(List.of(TestImages.FLOCI_AWS, TestImages.FLOCI_GCP))
                .allSatisfy(image -> assertThat(image.asCanonicalNameString()).contains("@sha256:"));
    }

    @Test
    void theRedisTestsRunOnRedisUnlessValkeyOrSapBtpsRedisIsAskedFor() {
        String before = System.getProperty("redis.server");
        try {
            System.clearProperty("redis.server");
            assertThat(TestImages.redisServer()).isEqualTo(TestImages.REDIS);
            System.setProperty("redis.server", " Valkey ");
            assertThat(TestImages.redisServer()).isEqualTo(TestImages.VALKEY);
            System.setProperty("redis.server", "Redis-7.0");
            assertThat(TestImages.redisServer()).isEqualTo(TestImages.REDIS_7_0);
            System.setProperty("redis.server", "redis");
            assertThat(TestImages.redisServer()).isEqualTo(TestImages.REDIS);
            System.setProperty("redis.server", "keydb");
            assertThatIllegalArgumentException().isThrownBy(TestImages::redisServer)
                    .withMessage("-Dredis.server is 'keydb'; it is redis, valkey or redis-7.0");
        }
        finally {
            if (before == null) {
                System.clearProperty("redis.server");
            }
            else {
                System.setProperty("redis.server", before);
            }
        }
    }

    private static List<DockerImageName> images() throws IllegalAccessException {
        List<DockerImageName> images = new ArrayList<>();
        for (Field field : TestImages.class.getFields()) {
            if (field.getType() == DockerImageName.class) {
                images.add((DockerImageName) field.get(null));
            }
        }
        return images;
    }
}
