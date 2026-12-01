package com.davidparry.factory.adapter.aws;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** {@code factory.dynamodb.*}: the memory tables' names and how the factory leases its context locks. */
@ConfigurationProperties("factory.dynamodb")
public class DynamoMemoryProperties {

    /** Starts every memory table's name, as in {@code factory-board}, so environments can share an account. */
    private String tablePrefix = "factory";

    /** How long a context lock outlives a holder that died; a live holder renews it every third of this. */
    private Duration lockLease = Duration.ofSeconds(30);

    public String getTablePrefix() {
        return this.tablePrefix;
    }

    public void setTablePrefix(String tablePrefix) {
        this.tablePrefix = tablePrefix;
    }

    public Duration getLockLease() {
        return this.lockLease;
    }

    public void setLockLease(Duration lockLease) {
        this.lockLease = lockLease;
    }
}
