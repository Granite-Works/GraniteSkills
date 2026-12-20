package dev.granite.graniteskills.common.source;

import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SourceLegacyAnvilIdsTest {

    @Test
    void supersededWhenCanonicalPresent() {
        assertTrue(SourceLegacyAnvilIds.isSupersededLegacy(
                "combine_weapon", Set.of("combine_weapon", "combine_weapon_per_level")));
        assertFalse(SourceLegacyAnvilIds.isSupersededLegacy(
                "combine_weapon_per_level", Set.of("combine_weapon_per_level")));
        assertTrue(SourceLegacyAnvilIds.isSupersededLegacy(
                "grindstone_levels", Set.of("grindstone_levels", "grindstone_per_level")));
    }
}
