package com.davidparry.factory.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.davidparry.factory.adapter.agent.SpecJar;
import com.davidparry.factory.adapter.agent.StdioSpecClient;
import com.davidparry.factory.adapter.assurance.ConfinedSecurityScanner;
import com.davidparry.factory.adapter.readiness.ApplicationSources;
import com.davidparry.factory.domain.assurance.SecurityScanner;

/**
 * Standalone security review of a repository named by a local path or a public URL. The tree is
 * confined as {@link ApplicationSources} confines an application, then scanned through the spec
 * server.
 */
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(SpecProperties.class)
public class SecurityScanConfig {

    @Bean
    SecurityScanner securityScanner(ApplicationSources sources, SpecProperties spec) {
        return new ConfinedSecurityScanner(sources, new StdioSpecClient(new SpecJar(spec.jar()), StdioSpecClient.Runs.OFF));
    }
}
