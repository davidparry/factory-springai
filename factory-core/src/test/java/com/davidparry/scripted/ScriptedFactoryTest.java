package com.davidparry.scripted;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;

/**
 * A test on the {@link ScriptedFactory}, with {@code scripted-factory.properties}: the design role
 * on the {@code anthropicScript}, the decision role on the {@code ollamaScript}, the phrase screen,
 * no improvement loop and retries without a pause. Those settings outrank the defaults Embabel
 * ships, and a test's own {@code @TestPropertySource(properties = ...)} outranks them.
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Documented
@SpringBootTest(classes = ScriptedFactory.class, webEnvironment = SpringBootTest.WebEnvironment.NONE)
@TestPropertySource(locations = "classpath:scripted-factory.properties")
public @interface ScriptedFactoryTest {
}
