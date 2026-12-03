package com.davidparry.factory;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * The Spring Boot entry point: {@link #main} starts the factory from the configuration classes
 * found under {@code com.davidparry.factory} and the auto-configuration of each packaged backend
 * module. Spring AI's chat memory is excluded here rather than in
 * {@code spring.autoconfigure.exclude}, which a profile replaces as a whole: a run keeps its history
 * on its Embabel blackboard, so nothing reads it. It is named rather than referenced because no
 * starter the factory packages brings it, and a dependency that adds it back must not turn it on.
 */
@SpringBootApplication(excludeName = FactoryApplication.CHAT_MEMORY)
public class FactoryApplication {

    static final String CHAT_MEMORY = "org.springframework.ai.model.chat.memory.autoconfigure.ChatMemoryAutoConfiguration";

    public static void main(String[] args) {
        SpringApplication.run(FactoryApplication.class, args);
    }
}
