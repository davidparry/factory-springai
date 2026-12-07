package com.davidparry.factory.admin;

import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * The admin API's token gate. Outside the local profile the process refuses to start without
 * {@code factory.admin.token}.
 */
@Configuration(proxyBeanMethods = false)
public class AdminConfig {

    @Bean
    AdminTokenFilter adminTokenFilter(Environment environment) {
        return new AdminTokenFilter(environment);
    }

    @Bean
    RunTokenFilter runTokenFilter(Environment environment) {
        return new RunTokenFilter(environment);
    }

    @Bean
    ApplicationRunner adminTokenRequired(Environment environment) {
        return args -> {
            String token = environment.getProperty("factory.admin.token", "");
            if (!AdminTokenFilter.local(environment) && token.isBlank()) {
                throw new IllegalStateException(
                        "factory.admin.token is required when the local profile is not active");
            }
        };
    }

    /** Turns an unknown pass id into a 404. */
    @RestControllerAdvice
    static class MissingPass {

        @ExceptionHandler(AdminController.NotFound.class)
        @ResponseStatus(HttpStatus.NOT_FOUND)
        String missing(AdminController.NotFound missing) {
            return missing.getMessage();
        }

        /**
         * A start without an owner, a risk tier this factory does not name, a client id that matches
         * more than one session, a blank reviewer, or a Prometheus window it does not offer.
         */
        @ExceptionHandler(IllegalArgumentException.class)
        @ResponseStatus(HttpStatus.BAD_REQUEST)
        String rejected(IllegalArgumentException rejected) {
            return rejected.getMessage();
        }
    }
}
