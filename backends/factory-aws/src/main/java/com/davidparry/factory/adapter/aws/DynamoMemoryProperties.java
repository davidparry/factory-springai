package com.davidparry.factory.adapter.aws;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** {@code factory.dynamodb.*}: the memory tables' names. */
@ConfigurationProperties("factory.dynamodb")
public class DynamoMemoryProperties {

    /** Starts every memory table's name, as in {@code factory-snapshots}, so environments can share an account. */
    private String tablePrefix = "factory";

    public String getTablePrefix() {
        return this.tablePrefix;
    }

    public void setTablePrefix(String tablePrefix) {
        this.tablePrefix = tablePrefix;
    }
}
