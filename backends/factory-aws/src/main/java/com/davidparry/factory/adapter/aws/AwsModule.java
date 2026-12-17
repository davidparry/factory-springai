package com.davidparry.factory.adapter.aws;

import java.util.Set;

import com.davidparry.factory.backend.BackendComponent;
import com.davidparry.factory.backend.FactoryModule;

/**
 * The aws module: messages on SQS and SNS, the archive on S3 and secrets on Secrets Manager as
 * {@code aws}, and spend, every memory part and episodes on DynamoDB as {@code dynamodb}.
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
            case BOARD, CONTEXT, LONG_TERM, LOCKS, SPEND, EPISODES -> Set.of("dynamodb");
            default -> Set.of();
        };
    }
}
