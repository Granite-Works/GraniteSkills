package dev.granite.graniteskills.fabric.loot.enchant;

import dev.granite.graniteskills.common.loot.enchant.LootEnchantEntry;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FabricLootEnchantmentsTest {

    @Test
    void chanceGateHonoursRollThreshold() {
        LootEnchantEntry always = new LootEnchantEntry("sharpness", 1, 1, 1.0);
        LootEnchantEntry never = new LootEnchantEntry("sharpness", 1, 1, 0.0);
        assertTrue(FabricLootEnchantments.passesChanceRoll(always, 0.99));
        assertTrue(FabricLootEnchantments.passesChanceRoll(always, 1.0));
        assertFalse(FabricLootEnchantments.passesChanceRoll(never, 0.01));
    }

    @Test
    void partialChanceAllowsRollsAtOrBelowThreshold() {
        LootEnchantEntry half = new LootEnchantEntry("looting", 1, 3, 0.5);
        assertTrue(FabricLootEnchantments.passesChanceRoll(half, 0.5));
        assertFalse(FabricLootEnchantments.passesChanceRoll(half, 0.5001));
    }

}
