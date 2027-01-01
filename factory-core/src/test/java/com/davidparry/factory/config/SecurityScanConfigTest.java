package com.davidparry.factory.config;

import java.nio.file.Path;
import java.time.Duration;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.davidparry.factory.adapter.readiness.ApplicationSources;
import com.davidparry.factory.domain.assurance.SecurityScanner;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SecurityScanConfigTest {

    @TempDir
    Path root;

    @Test
    void theBeanScansThroughTheConfinedSources() {
        ApplicationSources sources = new ApplicationSources(this.root.resolve("cache"), this.root, List.of(),
                ApplicationSources::resolve, Duration.ofSeconds(60), 32);
        SecurityScanner scanner = new SecurityScanConfig().securityScanner(sources,
                new SpecProperties("classpath:spec/no-such-server.jar", null));

        assertThat(scanner).isNotNull();
        assertThatThrownBy(() -> scanner.scan("git@github.com:acme/shop.git"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("A private repository is not cloned");
    }
}
