package com.davidparry.factory.hitl;

import java.util.concurrent.Executor;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import com.davidparry.factory.adapter.human.ApprovalResumeCoordinator;
import com.davidparry.factory.domain.memory.MemoryCodec;
import com.davidparry.factory.domain.memory.MemoryStore;
import com.davidparry.factory.domain.run.PassLocks;
import com.davidparry.factory.domain.run.RunDriver;

/**
 * The HITL API's headers and problem details, and the shared worker for decisions from both APIs.
 */
@Configuration(proxyBeanMethods = false)
public class HitlApiConfig {

    @Bean
    ApprovalResumeCoordinator approvalResumeCoordinator(MemoryStore memory, MemoryCodec codec, PassLocks locks,
            RunDriver runs, @Qualifier("applicationTaskExecutor") Executor executor) {
        return new ApprovalResumeCoordinator(memory, codec, locks, runs, executor);
    }

    @Bean
    ApprovalResumeWorker approvalResumeWorker(ApprovalResumeCoordinator coordinator) {
        return new ApprovalResumeWorker(coordinator);
    }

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
