package com.davidparry.factory.adapter.aws;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;

import com.davidparry.factory.backend.BackendComponent;
import com.davidparry.factory.backend.ConditionalOnBackend;
import com.davidparry.factory.config.CloudProperties;

/**
 * SQS and SNS for messages, S3 for the archive and Secrets Manager for secrets when their backend is
 * {@code aws}, and DynamoDB for spend when its backend is {@code dynamodb}. Core wraps each in the
 * run intake, notice, archive or secret source the domain uses, or in the token ledger every
 * instance shares. Each bean talks to one API.
 */
@AutoConfiguration
@ConditionalOnBackend({ "aws", "dynamodb" })
@EnableConfigurationProperties(AwsProperties.class)
public class AwsAutoConfiguration {

    @Bean(destroyMethod = "close")
    @ConditionalOnBackend(component = BackendComponent.MESSAGES, value = "aws")
    SqsMessageQueue awsIntakeQueue(AwsProperties aws, CloudProperties properties) {
        return new SqsMessageQueue(aws.endpoint(), properties.getMessages().getQueue());
    }

    @Bean(destroyMethod = "close")
    @ConditionalOnBackend(component = BackendComponent.MESSAGES, value = "aws")
    SnsMessageTopic awsStatusTopic(AwsProperties aws, CloudProperties properties) {
        return new SnsMessageTopic(aws.endpoint(), properties.getMessages().getTopic());
    }

    @Bean(destroyMethod = "close")
    @ConditionalOnBackend(component = BackendComponent.ARCHIVE, value = "aws")
    S3ObjectStore awsObjects(AwsProperties aws) {
        return new S3ObjectStore(aws.endpoint());
    }

    @Bean(destroyMethod = "close")
    @ConditionalOnBackend(component = BackendComponent.SECRETS, value = "aws")
    AwsSecretReader awsSecrets(AwsProperties aws) {
        return new AwsSecretReader(aws.endpoint());
    }

    @Bean(destroyMethod = "close")
    @ConditionalOnBackend(component = BackendComponent.SPEND, value = "dynamodb")
    DynamoSpendStore dynamoSpend(AwsProperties aws) {
        return new DynamoSpendStore(aws.endpoint());
    }
}
