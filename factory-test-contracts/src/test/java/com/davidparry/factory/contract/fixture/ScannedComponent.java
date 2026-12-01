package com.davidparry.factory.contract.fixture;

import org.springframework.context.annotation.Bean;
import org.springframework.stereotype.Component;

/** A module class the application's component scan would build, bean and all, whichever backends are chosen. */
@Component
public class ScannedComponent {

    @Bean
    public String scanned() {
        return "scanned";
    }
}
