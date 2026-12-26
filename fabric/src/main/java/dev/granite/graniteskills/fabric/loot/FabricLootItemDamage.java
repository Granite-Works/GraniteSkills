package dev.granite.graniteskills.fabric.loot;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.concurrent.ThreadLocalRandom;

/** Applies fractional durability damage to loot item stacks (Bukkit loot handler damage roll). */
public final class FabricLootItemDamage {

    private FabricLootItemDamage() {
    }

    public static @Nullable ItemStack applyDamage(@Nullable ItemStack drop, double minDamage, double maxDamage) {
        if (drop == null || drop.isEmpty()) {
            return drop;
        }
        if (minDamage == 0.0 && maxDamage == 0.0) {
            return drop;
        }
        if (minDamage < 0.0 || minDamage > 1.0 || maxDamage < 0.0 || maxDamage > 1.0 || minDamage > maxDamage) {
            return drop;
        }
        int maxDurability = drop.getMaxDamage();
        if (maxDurability <= 0) {
            return drop;
        }
        int minDamageValue = (int) (maxDurability * minDamage);
        int maxDamageValue = (int) (maxDurability * maxDamage);
        int damage;
        if (minDamage == maxDamage) {
            damage = maxDamageValue;
        } else {
            damage = ThreadLocalRandom.current().nextInt(minDamageValue, maxDamageValue + 1);
        }
        drop.set(DataComponents.DAMAGE, damage);
        return drop;
    }
}
