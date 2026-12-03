package com.davidparry.scripted;

import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.context.TypeExcludeFilter;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.context.annotation.Import;

import com.davidparry.factory.testsupport.ScriptedModels;

/**
 * The factory core as the application wires it, on Embabel, with every model scripted by
 * {@link ScriptedModels} and every backend in memory: the configuration {@link ScriptedFactoryTest}
 * boots.
 *
 * <p>It sits outside {@code com.davidparry.factory}, so neither the application's component scan
 * nor Spring Boot's search for a test's configuration finds it next to {@code FactoryApplication}.
 */
@SpringBootConfiguration(proxyBeanMethods = false)
@EnableAutoConfiguration(excludeName = ScriptedFactory.CHAT_MEMORY)
@ComponentScan(basePackages = { "com.davidparry.factory.config", "com.davidparry.factory.adapter.pass",
        "com.davidparry.factory.adapter.improvement", "com.davidparry.factory.observability" },
        excludeFilters = @ComponentScan.Filter(type = FilterType.CUSTOM, classes = TypeExcludeFilter.class))
@Import(ScriptedModels.class)
public class ScriptedFactory {

    static final String CHAT_MEMORY = "org.springframework.ai.model.chat.memory.autoconfigure.ChatMemoryAutoConfiguration";
}
