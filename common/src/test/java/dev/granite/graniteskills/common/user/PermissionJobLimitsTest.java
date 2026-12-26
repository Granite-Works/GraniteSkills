package dev.granite.graniteskills.common.user;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class PermissionJobLimitsTest {

    @Test
    void highestGrantedLimitWins() {
        assertEquals(5, PermissionJobLimits.highest(List.of(
                "graniteskills.jobs.limit.2",
                "graniteskills.jobs.limit.5",
                "graniteskills.jobs.limit.3",
                "graniteskills.multiplier.50")));
    }

    @Test
    void noGrantOrMalformedValuesFallBackToZero() {
        assertEquals(0, PermissionJobLimits.highest(null));
        assertEquals(0, PermissionJobLimits.highest(List.of()));
        assertEquals(0, PermissionJobLimits.highest(List.of(
                "graniteskills.jobs.limit.",
                "graniteskills.jobs.limit.two",
                "graniteskills.jobs.limit.1.5")));
    }
}
