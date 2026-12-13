package com.davidparry.factory.climcp;

import org.springframework.boot.Banner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Starts the local command MCP server. Standard output is the MCP channel, so the banner is off
 * and the process serves no HTTP port. The log configuration sends lines to standard error.
 */
@SpringBootApplication
public class CliMcpApplication {

    public static void main(String[] args) {
        SpringApplication application = new SpringApplication(CliMcpApplication.class);
        application.setBannerMode(Banner.Mode.OFF);
        application.setWebApplicationType(WebApplicationType.NONE);
        application.run(args);
    }
}
