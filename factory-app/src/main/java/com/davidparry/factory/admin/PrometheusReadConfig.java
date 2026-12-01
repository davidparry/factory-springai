package com.davidparry.factory.admin;

import java.net.http.HttpClient;
import java.time.Clock;
import java.time.Duration;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;

import tools.jackson.databind.json.JsonMapper;

/**
 * The client that reads {@code factory.prometheus.url}. An empty URL leaves the Prometheus tab
 * explaining that no server is configured, and does not stop startup. The class is not named
 * PrometheusConfig: Spring Boot already registers a bean of that name for the scrape endpoint.
 */
@Configuration(proxyBeanMethods = false)
public class PrometheusReadConfig {

    @Bean
    PrometheusClient prometheusClient(Environment environment) {
        HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();
        return new PrometheusClient(environment.getProperty("factory.prometheus.url", ""), http, Clock.systemUTC(),
                JsonMapper.builder().build());
    }
}
