package com.epam.module4.securityapp.controller;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import org.junit.jupiter.api.Test;

class DurationTextTests {

    @Test
    void writesSingularUnits() {
        assertThat(DurationText.of(Duration.ofMinutes(1))).isEqualTo("1 minute");
        assertThat(DurationText.of(Duration.ofSeconds(1))).isEqualTo("1 second");
        assertThat(DurationText.of(Duration.ofHours(1))).isEqualTo("1 hour");
    }

    @Test
    void writesPluralUnits() {
        assertThat(DurationText.of(Duration.ofMinutes(5))).isEqualTo("5 minutes");
        assertThat(DurationText.of(Duration.ofSeconds(30))).isEqualTo("30 seconds");
    }

    @Test
    void combinesUnits() {
        assertThat(DurationText.of(Duration.ofSeconds(90))).isEqualTo("1 minute 30 seconds");
        assertThat(DurationText.of(Duration.parse("PT2H5S"))).isEqualTo("2 hours 5 seconds");
    }

    @Test
    void countsDaysAsHours() {
        assertThat(DurationText.of(Duration.ofDays(1))).isEqualTo("24 hours");
    }

    @Test
    void writesDurationBelowOneSecondAsZeroSeconds() {
        assertThat(DurationText.of(Duration.ofMillis(500))).isEqualTo("0 seconds");
    }
}
