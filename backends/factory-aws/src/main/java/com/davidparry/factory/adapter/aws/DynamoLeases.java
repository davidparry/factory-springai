package com.davidparry.factory.adapter.aws;

import java.time.Instant;
import java.util.Map;
import java.util.Objects;

import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;

import com.davidparry.factory.adapter.memory.LeaseContextLocks;
import com.davidparry.factory.domain.memory.ContextId;

/**
 * Lease items in the context locks table, one per held context, for {@link LeaseContextLocks}.
 * Each change is one conditional write. The {@code ttl} attribute lets DynamoDB remove a lease
 * some time after it runs out.
 */
public final class DynamoLeases implements LeaseContextLocks.Leases {

    private final DynamoMemoryTables tables;

    public DynamoLeases(DynamoMemoryTables tables) {
        this.tables = Objects.requireNonNull(tables, "tables");
    }

    @Override
    public boolean take(ContextId context, String owner, Instant now, Instant expiresAt) {
        try {
            this.tables.dynamo().putItem(request -> request.tableName(this.tables.locks())
                    .item(Map.of("context", AttributeValue.fromS(context.value()), "owner", AttributeValue.fromS(owner),
                            "expiresAt", millis(expiresAt), "ttl", seconds(expiresAt)))
                    .conditionExpression("attribute_not_exists(#context) OR #expires < :now OR #owner = :owner")
                    .expressionAttributeNames(Map.of("#context", "context", "#expires", "expiresAt", "#owner", "owner"))
                    .expressionAttributeValues(Map.of(":now", millis(now), ":owner", AttributeValue.fromS(owner))));
            return true;
        }
        catch (ConditionalCheckFailedException held) {
            return false;
        }
    }

    @Override
    public boolean renew(ContextId context, String owner, Instant expiresAt) {
        try {
            this.tables.dynamo().updateItem(request -> request.tableName(this.tables.locks())
                    .key(key(context))
                    .updateExpression("SET #expires = :expires, #ttl = :ttl")
                    .conditionExpression("#owner = :owner")
                    .expressionAttributeNames(Map.of("#expires", "expiresAt", "#ttl", "ttl", "#owner", "owner"))
                    .expressionAttributeValues(Map.of(":expires", millis(expiresAt), ":ttl", seconds(expiresAt), ":owner",
                            AttributeValue.fromS(owner))));
            return true;
        }
        catch (ConditionalCheckFailedException lost) {
            return false;
        }
    }

    @Override
    public void release(ContextId context, String owner) {
        try {
            this.tables.dynamo().deleteItem(request -> request.tableName(this.tables.locks())
                    .key(key(context))
                    .conditionExpression("#owner = :owner")
                    .expressionAttributeNames(Map.of("#owner", "owner"))
                    .expressionAttributeValues(Map.of(":owner", AttributeValue.fromS(owner))));
        }
        catch (ConditionalCheckFailedException notHeld) {
            // Another owner holds it now, or nobody does.
        }
    }

    private static Map<String, AttributeValue> key(ContextId context) {
        return Map.of("context", AttributeValue.fromS(context.value()));
    }

    private static AttributeValue millis(Instant at) {
        return AttributeValue.fromN(Long.toString(at.toEpochMilli()));
    }

    private static AttributeValue seconds(Instant at) {
        return AttributeValue.fromN(Long.toString(at.getEpochSecond()));
    }
}
