package dev.granite.graniteskills.fabric.ui;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

class FabricGraniteSidebarScoreboardTest {

    @Test
    void objectiveNameUsesSixteenCharsAndDiffersPerUuid() {
        UUID a = UUID.fromString("11111111-2222-3333-4444-555555555501");
        UUID b = UUID.fromString("22222222-3333-4444-5555-666666666602");
        String objA = FabricGraniteSidebarScoreboard.objectiveName(a);
        String objB = FabricGraniteSidebarScoreboard.objectiveName(b);
        assertEquals(16, objA.length());
        assertEquals(16, objB.length());
        assertNotEquals(objA, objB);
    }
}
