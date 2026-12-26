package dev.granite.graniteskills.fabric.loot.enchant;

import dev.granite.graniteskills.common.loot.enchant.LootEnchantEntry;
import dev.granite.graniteskills.common.loot.enchant.LootEnchantList;
import org.junit.jupiter.api.Test;
import org.spongepowered.configurate.yaml.YamlConfigurationLoader;

import static org.junit.jupiter.api.Assertions.assertEquals;

class FabricLootEnchantParserTest {

    @Test
    void parsesMapAndShorthandEnchantmentEntries() throws Exception {
        String yaml =
                """
                enchantments:
                  - sharpness 3
                  - name: looting
                    level: 2-4
                    chance: 0.5
                """;
        var node = YamlConfigurationLoader.builder().buildAndLoadString(yaml);
        LootEnchantList list = FabricLootEnchantParser.parseSingleEnchantList(node);
        assertEquals(2, list.entries().size());
        LootEnchantEntry first = list.entries().get(0);
        assertEquals("sharpness", first.enchantName());
        assertEquals(3, first.minLevel());
        assertEquals(3, first.maxLevel());
        assertEquals(1.0, first.chance());
        LootEnchantEntry second = list.entries().get(1);
        assertEquals("looting", second.enchantName());
        assertEquals(2, second.minLevel());
        assertEquals(4, second.maxLevel());
        assertEquals(0.5, second.chance());
    }

    @Test
    void parseLevelHandlesRanges() {
        assertEquals(1, FabricLootEnchantParser.parseLevel("1").minLevel());
        assertEquals(5, FabricLootEnchantParser.parseLevel("3-5").maxLevel());
    }
}
