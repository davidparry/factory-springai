package com.davidparry.factory.adapter.redis;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import org.junit.jupiter.api.Test;
import org.springframework.integration.redis.util.RedisLockRegistry;

import com.davidparry.factory.adapter.redis.fixture.LocksBesideTheRegistry;

import static org.assertj.core.api.Assertions.assertThat;

class RedisArchitectureRulesTest {

    @Test
    void lockingBesideTheContextLocksIsRefused() {
        JavaClasses module = new ClassFileImporter().importClasses(LocksBesideTheRegistry.class);

        assertThat(RedisArchitectureTest.onlyTheContextLocksUseTheLockRegistry.evaluate(module).getFailureReport()
            .getDetails())
            .allSatisfy(detail -> assertThat(detail).contains(LocksBesideTheRegistry.class.getName())
                .contains("org.springframework.integration."))
            .anySatisfy(detail -> assertThat(detail).contains(RedisLockRegistry.class.getName()));
    }
}
