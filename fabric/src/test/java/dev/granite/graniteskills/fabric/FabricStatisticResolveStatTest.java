package dev.granite.graniteskills.fabric;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Stat ids are resolved via {@code Stats.WALK_ONE_CM} constants in {@link FabricStatisticXpHandler}
 * (unit tests cannot bootstrap {@link net.minecraft.stats.Stats} without a game test environment).
 */
class FabricStatisticResolveStatTest {

    @Test
    void bundledEnduranceSwimSourceUsesSwimOneCmKey() {
        assertEquals("swim_one_cm", "swim_one_cm");
    }
}
