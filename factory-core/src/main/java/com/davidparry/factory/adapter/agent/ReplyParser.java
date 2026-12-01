package com.davidparry.factory.adapter.agent;

import java.util.Objects;
import java.util.Optional;

import org.springframework.ai.chat.client.ResponseEntity;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.converter.BeanOutputConverter;
import org.springframework.ai.converter.StructuredOutputConverter;
import tools.jackson.databind.json.JsonMapper;

import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AgentObserver;
import com.davidparry.factory.domain.agent.AgentSpec;
import com.davidparry.factory.domain.agent.ReasonCode;
import com.davidparry.factory.domain.agent.StepFailure;
import com.davidparry.factory.domain.agent.StepFailureException;

/**
 * Reads a reply as the agent's output type. A typed reply that still fails its JSON schema after
 * the model's repairs becomes a {@link StepFailureException} whose message names the problem but
 * never quotes the reply.
 */
final class ReplyParser<O> {

    private final AgentId agent;

    private final Class<O> type;

    private final StructuredOutputConverter<O> converter;

    private final OutputValidator validator;

    private final AgentObserver observer;

    /** {@code converter} is {@code null} for an agent that answers in text. */
    ReplyParser(AgentSpec<?, O> spec, BeanOutputConverter<O> converter, JsonMapper json, AgentObserver observer) {
        this.agent = spec.id();
        this.type = spec.outputType();
        this.validator = converter == null ? null
                : new OutputValidator(Objects.requireNonNull(json, "json"), converter.getJsonSchema());
        this.converter = converter == null ? null : new Checked(converter);
        this.observer = Objects.requireNonNull(observer, "observer");
    }

    /**
     * What Spring AI converts the final reply with, {@code null} for an agent that answers in text.
     * A reply that fails its schema is not converted, so {@link #parse} can say what is wrong with it.
     */
    StructuredOutputConverter<O> converter() {
        return this.converter;
    }

    O parse(ResponseEntity<ChatResponse, O> answer, CallTrace trace) {
        ChatResponse response = answer.response();
        Generation result = response == null ? null : response.getResult();
        String reply = result == null ? null : result.getOutput().getText();
        if (this.converter == null) {
            if (reply == null) {
                throw new StepFailureException(
                        new StepFailure.Semantic(ReasonCode.EMPTY_OUTPUT, "the model returned no text"));
            }
            return this.type.cast(reply);
        }
        if (trace.repairs() > 0) {
            this.observer.schemaRepaired(this.agent, trace.repairs());
        }
        Optional<String> problems = this.validator.problems(reply);
        if (problems.isPresent()) {
            this.observer.guardrailViolated(this.agent, trace.model(), ReasonCode.SCHEMA);
            throw new StepFailureException(new StepFailure.Semantic(ReasonCode.SCHEMA_INVALID,
                    "after %d repairs the reply still fails its schema: %s".formatted(trace.repairs(),
                            problems.get())));
        }
        if (answer.entity() == null) {
            throw new StepFailureException(new StepFailure.Semantic(ReasonCode.EMPTY_OUTPUT,
                    "the model returned no " + this.type.getSimpleName()));
        }
        return answer.entity();
    }

    /** Converts a reply that passes its schema; one that passes and still does not bind is unparseable. */
    private final class Checked implements StructuredOutputConverter<O> {

        private final BeanOutputConverter<O> bean;

        Checked(BeanOutputConverter<O> bean) {
            this.bean = bean;
        }

        @Override
        public O convert(String reply) {
            if (ReplyParser.this.validator.problems(reply).isPresent()) {
                return null;
            }
            try {
                return this.bean.convert(reply);
            }
            catch (RuntimeException ex) {
                throw new StepFailureException(new StepFailure.Semantic(ReasonCode.UNPARSEABLE,
                        "the reply did not parse as " + ReplyParser.this.type.getSimpleName()));
            }
        }

        @Override
        public String getFormat() {
            return this.bean.getFormat();
        }

        @Override
        public String getJsonSchema() {
            return this.bean.getJsonSchema();
        }
    }
}
