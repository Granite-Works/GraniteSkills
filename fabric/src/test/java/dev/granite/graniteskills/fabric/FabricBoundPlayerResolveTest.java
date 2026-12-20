package dev.granite.graniteskills.fabric;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FabricBoundPlayerResolveTest {

    @Test
    void listedWinsOverDifferentBound() {
        Object listed = new Object();
        Object bound = new Object();
        assertSame(listed, FabricBoundPlayerResolve.select(listed, bound));
        assertTrue(FabricBoundPlayerResolve.stale(listed, bound));
    }

    @Test
    void sameListedAndBoundIsNotStale() {
        Object listed = new Object();
        assertSame(listed, FabricBoundPlayerResolve.select(listed, listed));
        assertFalse(FabricBoundPlayerResolve.stale(listed, listed));
    }

    @Test
    void absentListedKeepsTransitionalBound() {
        Object bound = new Object();
        assertSame(bound, FabricBoundPlayerResolve.select(null, bound));
        assertFalse(FabricBoundPlayerResolve.stale(null, bound));
        assertNull(FabricBoundPlayerResolve.select(null, null));
    }
}
