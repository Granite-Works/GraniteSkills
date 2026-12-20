package dev.granite.graniteskills.common.mana;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ManaReuseCooldownTest {

    @Test
    void standardScaling_cappedAt120() {
        assertEquals(120.0, ManaReuseCooldown.effectiveSeconds(200, -5, 1), 0.001);
        assertEquals(120.0, ManaReuseCooldown.effectiveSeconds(200, -5, 17), 0.001);
        assertEquals(115.0, ManaReuseCooldown.effectiveSeconds(200, -5, 18), 0.001);
        assertEquals(75.0, ManaReuseCooldown.effectiveSeconds(200, -5, 26), 0.001);
    }

    @Test
    void sharpHook_belowCap() {
        assertEquals(2.0, ManaReuseCooldown.effectiveSeconds(2, -0.1, 1), 0.001);
        assertEquals(1.6, ManaReuseCooldown.effectiveSeconds(2, -0.1, 5), 0.001);
    }

    @Test
    void chargedShot_immediateReuse() {
        assertEquals(0.0, ManaReuseCooldown.effectiveSeconds(0, 0, 5), 0.001);
    }

    @Test
    void exactlyAtCap_notRaised() {
        assertEquals(120.0, ManaReuseCooldown.effectiveSeconds(120, -5, 1), 0.001);
    }
}
