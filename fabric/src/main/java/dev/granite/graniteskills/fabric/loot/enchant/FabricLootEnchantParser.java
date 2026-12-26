package dev.granite.graniteskills.fabric.loot.enchant;

import dev.granite.graniteskills.common.loot.enchant.LootEnchantEntry;
import dev.granite.graniteskills.common.loot.enchant.LootEnchantList;
import dev.granite.graniteskills.common.loot.enchant.LootEnchantments;
import org.spongepowered.configurate.ConfigurationNode;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Enchant list parsing from loot item YAML (mirrors Bukkit {@code ItemLootParser} enchant section). */
public final class FabricLootEnchantParser {

    private FabricLootEnchantParser() {
    }

    public static LootEnchantments parsePossibleEnchants(ConfigurationNode config) {
        Map<LootEnchantList, Integer> possibleEnchants = new HashMap<>();
        if (config.hasChild("enchantments")) {
            LootEnchantList singleList = parseSingleEnchantList(config);
            possibleEnchants.put(singleList, 1);
        }
        return new LootEnchantments(Map.copyOf(possibleEnchants));
    }

    public static LootEnchantList parseSingleEnchantList(ConfigurationNode config) {
        List<LootEnchantEntry> entryList = new ArrayList<>();
        for (ConfigurationNode enchantment : config.node("enchantments").childrenList()) {
            String enchantmentName;
            String levelString = "1";
            double chance = 1.0;

            if (enchantment.isMap()) {
                enchantmentName = enchantment.node("name").getString("").toLowerCase(Locale.ROOT);
                levelString = enchantment.node("level").getString("1");
                chance = Double.parseDouble(enchantment.node("chance").getString("1.0"));
            } else {
                String[] splitEntry = enchantment.getString("").split(" ");
                enchantmentName = splitEntry[0].toLowerCase(Locale.ROOT);
                if (splitEntry.length > 1) {
                    levelString = splitEntry[1];
                }
            }

            FabricLootEnchantLevel enchantLevel = parseLevel(levelString);
            LootEnchantEntry entry = new LootEnchantEntry(enchantmentName, enchantLevel.minLevel(), enchantLevel.maxLevel(), chance);
            entryList.add(entry);
        }
        return new LootEnchantList(entryList);
    }

    public static FabricLootEnchantLevel parseLevel(String levelString) {
        if (levelString.contains("-")) {
            String[] splitLevel = levelString.split("-");
            int minLevel = Integer.parseInt(splitLevel[0].trim());
            int maxLevel = Integer.parseInt(splitLevel[1].trim());
            return new FabricLootEnchantLevel(minLevel, maxLevel);
        }
        int fixedLevel = Integer.parseInt(levelString.trim());
        return new FabricLootEnchantLevel(fixedLevel, fixedLevel);
    }
}
