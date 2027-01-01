package com.davidparry.factory.admin;

import java.util.Map;

import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.context.properties.bind.Bindable;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * The admin API's token gate. The process refuses to start without {@code factory.admin.token} or
 * a person under {@code factory.admin.people} outside the local profile, and on it too once an inbox
 * sends notices outside this process. Outside the local profile it also refuses to start without
 * {@code factory.runs.token}.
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
    MetricsTokenFilter metricsTokenFilter(Environment environment) {
        return new MetricsTokenFilter(environment);
    }

    @Bean
    ApplicationRunner adminTokenRequired(Environment environment) {
        return args -> {
            if (!AdminTokenFilter.tokens(environment).isEmpty()) {
                return;
            }
            if (!AdminTokenFilter.local(environment)) {
                throw new IllegalStateException("factory.admin.token is required when the local profile is not "
                        + "active, unless factory.admin.people gives each person a token");
            }
            if (leavesProcess(environment)) {
                throw new IllegalStateException("factory.admin.token is required when an inbox sends notices "
                        + "outside this process, unless factory.admin.people gives each person a token");
            }
        };
    }

    @Bean
    ApplicationRunner runTokenRequired(Environment environment) {
        return args -> {
            if (!environment.getProperty("factory.runs.token", "").isBlank()) {
                return;
            }
            if (!AdminTokenFilter.local(environment)) {
                throw new IllegalStateException("factory.runs.token is required when the local profile is not active");
            }
        };
    }

    /** Whether an inbox under {@code factory.hitl.inboxes} is of any type but {@code memory}. */
    static boolean leavesProcess(Environment environment) {
        return Binder.get(environment).bind("factory.hitl.inboxes", Bindable.mapOf(String.class, InboxType.class))
                .orElse(Map.of()).values().stream().anyMatch(inbox -> !"memory".equals(inbox.type()));
    }

    /** The one setting of an inbox this gate reads. */
    record InboxType(String type) {
    }

    /** Turns an unknown pass id into a 404, and a context edit made against a replaced version into a 409. */
    @RestControllerAdvice
    static class MissingPass {

        @ExceptionHandler(AdminController.NotFound.class)
        @ResponseStatus(HttpStatus.NOT_FOUND)
        String missing(AdminController.NotFound missing) {
            return missing.getMessage();
        }

        @ExceptionHandler(ContextAdminController.Stale.class)
        @ResponseStatus(HttpStatus.CONFLICT)
        String stale(ContextAdminController.Stale stale) {
            return stale.getMessage();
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
