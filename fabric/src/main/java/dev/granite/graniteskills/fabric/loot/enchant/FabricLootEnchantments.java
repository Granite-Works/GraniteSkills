package dev.granite.graniteskills.fabric.loot.enchant;

import dev.granite.graniteskills.api.loot.LootTable;
import dev.granite.graniteskills.common.loot.enchant.LootEnchantEntry;
import dev.granite.graniteskills.common.loot.enchant.LootEnchantList;
import dev.granite.graniteskills.common.loot.enchant.LootEnchantments;
import dev.granite.graniteskills.fabric.FabricGraniteSkills;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.concurrent.ThreadLocalRandom;

/** Rolls and applies loot enchantments using the Minecraft registry (Bukkit {@code BukkitLootEnchantments}). */
public final class FabricLootEnchantments {

    private final LootEnchantments lootEnchantments;
    private final Random random;

    public FabricLootEnchantments(LootEnchantments lootEnchantments) {
        this(lootEnchantments, ThreadLocalRandom.current());
    }

    FabricLootEnchantments(LootEnchantments lootEnchantments, Random random) {
        this.lootEnchantments = lootEnchantments;
        this.random = random;
    }

    public void applyEnchantments(ItemStack item, FabricGraniteSkills plugin, LootTable table) {
        if (item == null || item.isEmpty()) {
            return;
        }
        LootEnchantList list = selectEnchantList();
        if (list == null) {
            return;
        }
        List<RolledEnchant> enchants = rollEnchants(plugin, table, list);
        boolean book = item.is(Items.ENCHANTED_BOOK);
        ItemEnchantments.Mutable applied = new ItemEnchantments.Mutable(
                item.getOrDefault(book ? DataComponents.STORED_ENCHANTMENTS : DataComponents.ENCHANTMENTS,
                        ItemEnchantments.EMPTY));
        var lookup = plugin.getServer().registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        for (RolledEnchant rolled : enchants) {
            Holder<Enchantment> holder = rolled.holder();
            if (holder == null) {
                continue;
            }
            applied.set(holder, rolled.level());
        }
        if (book) {
            item.set(DataComponents.STORED_ENCHANTMENTS, applied.toImmutable());
        } else {
            item.set(DataComponents.ENCHANTMENTS, applied.toImmutable());
        }
    }

    public List<RolledEnchant> rollEnchants(FabricGraniteSkills plugin, LootTable table, LootEnchantList list) {
        return rollEnchants(plugin.getServer().registryAccess(), table, list, plugin);
    }

    List<RolledEnchant> rollEnchants(net.minecraft.core.RegistryAccess access, LootTable table, LootEnchantList list,
            @Nullable FabricGraniteSkills plugin) {
        List<RolledEnchant> rolled = new ArrayList<>();
        var lookup = access.lookupOrThrow(Registries.ENCHANTMENT);
        for (LootEnchantEntry entry : list.entries()) {
            Identifier id = Identifier.withDefaultNamespace(entry.enchantName().toLowerCase(Locale.ROOT));
            Holder<Enchantment> enchantment = lookup.get(id).orElse(null);
            double chanceRoll = entry.chance() < 1.0 ? random.nextDouble() : 1.0;
            if (enchantment != null) {
                if (passesChanceRoll(entry, chanceRoll)) {
                    int rolledLevel = random.nextInt(entry.minLevel(), entry.maxLevel() + 1);
                    rolled.add(new RolledEnchant(enchantment, rolledLevel));
                }
            } else if (plugin != null) {
                plugin.logger().warn("Error while rolling enchant in loot table " + table.getId() + ": "
                        + "Could not find enchantment in Minecraft registry with key " + entry.enchantName());
            }
        }
        return rolled;
    }

    @Nullable
    private LootEnchantList selectEnchantList() {
        if (lootEnchantments.possibleEnchants().isEmpty()) {
            return null;
        }
        int totalWeight = lootEnchantments.possibleEnchants().values().stream().reduce(Integer::sum).orElse(0);
        if (totalWeight == 0) {
            return null;
        }
        int selected = random.nextInt(totalWeight);
        int currentWeight = 0;
        LootEnchantList selectedList = null;
        for (LootEnchantList list : lootEnchantments.possibleEnchants().keySet()) {
            int listWeight = lootEnchantments.possibleEnchants().getOrDefault(list, 0);
            if (selected >= currentWeight && selected < currentWeight + listWeight) {
                selectedList = list;
                break;
            }
            currentWeight += listWeight;
        }
        return selectedList;
    }

    static boolean passesChanceRoll(LootEnchantEntry entry, double roll) {
        return roll <= entry.chance();
    }

    public record RolledEnchant(Holder<Enchantment> holder, int level) {
    }
}
