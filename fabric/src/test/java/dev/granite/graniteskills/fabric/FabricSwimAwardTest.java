package dev.granite.graniteskills.fabric;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FabricSwimAwardTest {

    @Test
    void horizontalCmFloorsAndCaps() {
        assertEquals(0, FabricSwimAward.horizontalCmSince(0, 0, 0.005, 0));
        assertEquals(70, FabricSwimAward.horizontalCmSince(0, 0, 0, 0.7));
        assertEquals(FabricSwimAward.MAX_CM_PER_TICK,
                FabricSwimAward.horizontalCmSince(0, 0, 10, 0));
    }

    @Test
    void firstSampleWithoutBaselineIsZero() {
        assertEquals(0, FabricSwimAward.horizontalCmSince(Double.NaN, 0, 1, 1));
    }

    @Test
    void swimOneCmContractDocumentsSprintSwim() {
        // Documented vanilla: swim_one_cm is sprint-swimming, not casual surface paddling.
        assertTrue(FabricSwimAward.MAX_CM_PER_TICK > 0 && FabricSwimAward.MAX_CM_PER_TICK < 500);
    }
}
