package com.davidparry.factory.hitl;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * The HITL API's headers, and its errors as problem details, ahead of the admin API's plain-string
 * errors, which keep applying everywhere else.
 */
@Configuration(proxyBeanMethods = false)
public class HitlApiConfig {

    @Bean
    HitlHeaders hitlHeaders() {
        return new HitlHeaders();
    }

    /** A malformed request as a problem detail, without the message of what refused it. */
    @RestControllerAdvice(assignableTypes = HitlController.class)
    @Order(Ordered.HIGHEST_PRECEDENCE)
    static class Problems {

        @ExceptionHandler(IllegalArgumentException.class)
        ResponseEntity<ProblemDetail> rejected(IllegalArgumentException rejected) {
            return HitlController.problem(HttpStatus.BAD_REQUEST, "bad-request", "The request is malformed");
        }
    }
}
