package dev.granite.graniteskills.fabric.loot.context;

import dev.granite.graniteskills.api.loot.LootContext;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;

import java.util.Locale;

/** Fabric counterpart to Bukkit {@link dev.granite.graniteskills.bukkit.loot.context.MobContext}. */
public record FabricMobContext(EntityType<?> entityType) implements LootContext {

    @Override
    public String getName() {
        return BuiltInRegistries.ENTITY_TYPE.getKey(entityType).getPath().toLowerCase(Locale.ROOT);
    }
}
