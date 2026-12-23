package com.example.helpdesk.service;

import com.example.helpdesk.domain.Priority;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SlaCalculatorTest {

    private final SlaCalculator calculator = new SlaCalculator(List.of(
            new FixedSlaPolicy(Priority.HIGH, Duration.ofHours(8)),
            new FixedSlaPolicy(Priority.LOW, Duration.ofHours(72))));

    @Test
    void returnsDeadlineOfMatchingPolicy() {
        assertThat(calculator.deadlineFor(Priority.HIGH)).isEqualTo(Duration.ofHours(8));
    }

    @Test
    void failsWhenNoPolicyDefined() {
        assertThatThrownBy(() -> calculator.deadlineFor(Priority.CRITICAL))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("CRITICAL");
    }
}
