package com.epam.module4.securityapp.controller;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/**
 * Writes a duration the way people read it, such as {@code 1 minute 30 seconds}.
 */
final class DurationText {

    private DurationText() {
    }

    static String of(Duration duration) {
        List<String> parts = new ArrayList<>();
        addPart(parts, duration.toHours(), "hour");
        addPart(parts, duration.toMinutesPart(), "minute");
        addPart(parts, duration.toSecondsPart(), "second");
        return parts.isEmpty() ? "0 seconds" : String.join(" ", parts);
    }

    private static void addPart(List<String> parts, long amount, String unit) {
        if (amount > 0) {
            parts.add(amount + " " + unit + (amount == 1 ? "" : "s"));
        }
    }
}
