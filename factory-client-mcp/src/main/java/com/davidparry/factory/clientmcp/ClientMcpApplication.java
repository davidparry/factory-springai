package com.davidparry.factory.clientmcp;

import org.springframework.boot.Banner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Starts the local client MCP server. Standard output is the MCP channel, so the banner is off
 * and the process serves no HTTP port. The log configuration sends lines to standard error.
 */
@SpringBootApplication
public class ClientMcpApplication {

    public static void main(String[] args) {
        SpringApplication application = new SpringApplication(ClientMcpApplication.class);
        application.setBannerMode(Banner.Mode.OFF);
        application.setWebApplicationType(WebApplicationType.NONE);
        application.run(args);
    }
}
