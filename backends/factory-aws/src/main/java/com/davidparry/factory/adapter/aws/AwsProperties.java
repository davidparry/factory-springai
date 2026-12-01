package com.davidparry.factory.adapter.aws;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * {@code factory.aws}: the region, credentials and endpoint the AWS adapters use. The region
 * defaults to {@code us-east-1}; left empty, the endpoint is the region's own and the credentials
 * come from the SDK's default chain, as in production. Tests set all four to Floci's.
 */
@ConfigurationProperties("factory.aws")
public class AwsProperties {

    private String endpoint = "";

    private String region = "us-east-1";

    private String accessKey = "";

    private String secretKey = "";

    public String getEndpoint() {
        return this.endpoint;
    }

    public void setEndpoint(String endpoint) {
        this.endpoint = endpoint;
    }

    public String getRegion() {
        return this.region;
    }

    public void setRegion(String region) {
        this.region = region;
    }

    public String getAccessKey() {
        return this.accessKey;
    }

    public void setAccessKey(String accessKey) {
        this.accessKey = accessKey;
    }

    public String getSecretKey() {
        return this.secretKey;
    }

    public void setSecretKey(String secretKey) {
        this.secretKey = secretKey;
    }

    AwsEndpoint endpoint() {
        return AwsEndpoint.of(this.endpoint, this.region, this.accessKey, this.secretKey);
    }
}
