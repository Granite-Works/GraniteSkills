package dev.granite.graniteskills.fabric.loot.context;

import com.google.common.collect.Sets;
import dev.granite.graniteskills.api.loot.LootContext;
import dev.granite.graniteskills.common.loot.ContextProvider;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.configurate.ConfigurationNode;
import org.spongepowered.configurate.serialize.SerializationException;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Parses {@code mobs:} loot pool filters (Bukkit {@link dev.granite.graniteskills.bukkit.loot.context.MobContextProvider}). */
public final class FabricMobContextProvider extends ContextProvider {

    public FabricMobContextProvider() {
        super("mobs");
    }

    @Override
    public @Nullable Set<LootContext> parseContext(ConfigurationNode config) throws SerializationException {
        Set<LootContext> contexts = Sets.newConcurrentHashSet();
        if (config.node("mobs").virtual()) {
            return contexts;
        }
        List<String> mobList = config.node("mobs").getList(String.class, new ArrayList<>());
        for (String name : mobList) {
            EntityType<?> entityType = resolveEntityType(name);
            if (entityType != null) {
                contexts.add(new FabricMobContext(entityType));
            }
        }
        return contexts;
    }

    static @Nullable EntityType<?> resolveEntityType(String name) {
        if (name == null || name.isBlank()) {
            return null;
        }
        String trimmed = name.trim();
        Identifier id;
        if (trimmed.contains(":")) {
            id = Identifier.parse(trimmed.toLowerCase(Locale.ROOT));
        } else {
            id = Identifier.withDefaultNamespace(trimmed.toLowerCase(Locale.ROOT));
        }
        return BuiltInRegistries.ENTITY_TYPE.getOptional(id).orElse(null);
    }
}
