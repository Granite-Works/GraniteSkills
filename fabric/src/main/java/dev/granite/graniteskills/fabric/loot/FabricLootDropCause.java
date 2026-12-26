package dev.granite.graniteskills.fabric.loot;

import dev.granite.graniteskills.api.loot.LootDropCause;

/** Loot drop reasons used on Fabric before the public API event batch lands. */
public enum FabricLootDropCause implements LootDropCause {
    SKILL_LOOT_TABLE,
    MOB_LOOT_TABLE,
    LUCK_DOUBLE_DROP,
    FISHING_OTHER_LOOT,
    TREASURE_HUNTER,
    EPIC_CATCH,
    METAL_DETECTOR,
    LUCKY_SPADES,
    EXCAVATION_OTHER_LOOT,
    MINING_OTHER_LOOT,
    FORAGING_OTHER_LOOT,
    FARMING_OTHER_LOOT,
    FARMING_LUCK,
    FORAGING_LUCK,
    MINING_LUCK,
    FISHING_LUCK,
    EXCAVATION_LUCK,
    UNKNOWN
}
