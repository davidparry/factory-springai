package com.davidparry.factory.contract;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ArrivalsTest {

    @Test
    void whatIsStillMissingIsAskedForUntilEnoughHasArrived() {
        List<Integer> asked = new ArrayList<>();

        List<String> arrived = Arrivals.collect(3, Duration.ofSeconds(10), missing -> {
            asked.add(missing);
            return List.of("body-" + missing);
        });

        assertThat(arrived).containsExactly("body-3", "body-2", "body-1");
        assertThat(asked).containsExactly(3, 2, 1);
    }

    @Test
    void whatArrivedBeforeTheWaitRanOutIsAllThereIs() {
        assertThat(Arrivals.collect(1, Duration.ofMillis(20), missing -> List.<String>of())).isEmpty();
    }
}
