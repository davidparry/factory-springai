package com.davidparry.factory.adapter.aws;

import java.util.Set;

import com.davidparry.factory.backend.BackendComponent;
import com.davidparry.factory.backend.FactoryModule;

/**
 * The aws module: messages on SQS and SNS, the archive on S3 and secrets on Secrets Manager as
 * {@code aws}, and spend, run snapshots, contexts and long-term memory on DynamoDB as
 * {@code dynamodb}.
 */
public final class AwsModule implements FactoryModule {

    @Override
    public String name() {
        return "aws";
    }

    @Override
    public Set<String> backends(BackendComponent component) {
        return switch (component) {
            case MESSAGES, ARCHIVE, SECRETS -> Set.of("aws");
            case BOARD, CONTEXT, LONG_TERM, SPEND -> Set.of("dynamodb");
            default -> Set.of();
        };
    }
}
