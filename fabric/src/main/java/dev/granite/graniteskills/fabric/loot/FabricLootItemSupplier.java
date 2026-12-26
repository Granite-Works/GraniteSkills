package dev.granite.graniteskills.fabric.loot;

import dev.granite.graniteskills.api.loot.LootTable;
import dev.granite.graniteskills.common.loot.ItemSupplier;
import dev.granite.graniteskills.fabric.FabricGraniteSkills;
import dev.granite.graniteskills.fabric.loot.enchant.FabricLootEnchantments;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** Supplies rolled loot stacks including random enchantments (Bukkit {@code BukkitItemSupplier}). */
public final class FabricLootItemSupplier {

    private FabricLootItemSupplier() {
    }

    public static @Nullable ItemStack supplyItem(FabricGraniteSkills plugin, LootTable table, ItemSupplier supplier) {
        ItemStack template = FabricLootTemplateSupplier.supplyTemplate(supplier);
        if (template == null || template.isEmpty()) {
            return null;
        }
        ItemStack item = template.copy();
        if (supplier.enchantments() != null && !supplier.enchantments().possibleEnchants().isEmpty()) {
            new FabricLootEnchantments(supplier.enchantments()).applyEnchantments(item, plugin, table);
        }
        return item;
    }
}
