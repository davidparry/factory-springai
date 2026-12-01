package com.davidparry.factory;

import org.springframework.ai.model.chat.memory.autoconfigure.ChatMemoryAutoConfiguration;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * The Spring Boot entry point: {@link #main} starts the factory from the configuration classes
 * found under {@code com.davidparry.factory} and the auto-configuration of each packaged backend
 * module. Spring AI's chat memory is excluded here rather than in
 * {@code spring.autoconfigure.exclude}, which a profile replaces as a whole: agents keep their
 * history on the board, so nothing reads it.
 */
@SpringBootApplication(exclude = ChatMemoryAutoConfiguration.class)
public class FactoryApplication {

    public static void main(String[] args) {
        SpringApplication.run(FactoryApplication.class, args);
    }
}
