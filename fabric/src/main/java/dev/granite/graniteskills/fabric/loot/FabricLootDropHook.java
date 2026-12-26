package dev.granite.graniteskills.fabric.loot;

import dev.granite.graniteskills.common.user.User;
import dev.granite.graniteskills.fabric.FabricGraniteSkills;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Internal Fabric listener hook with cancel/modify semantics like Bukkit {@code LootDropEvent}
 * (full API event batch is separate).
 */
public final class FabricLootDropHook {

    public interface Listener {
        void onLootDrop(FabricLootDropEvent event);
    }

    private static final List<Listener> LISTENERS = new CopyOnWriteArrayList<>();

    private FabricLootDropHook() {
    }

    public static void register(Listener listener) {
        if (listener != null) {
            LISTENERS.add(listener);
        }
    }

    public static void unregister(Listener listener) {
        LISTENERS.remove(listener);
    }

    /**
     * Fires listeners and delivers the (possibly modified) stack. Returns {@code false} when cancelled.
     */
    public static boolean deliver(FabricGraniteSkills plugin, ServerPlayer player, ServerLevel level, BlockPos pos,
            User user, ItemStack drop, FabricLootDropCause cause, boolean toInventory) {
        if (drop == null || drop.isEmpty()) {
            return false;
        }
        FabricLootDropEvent event = new FabricLootDropEvent(player, user, drop.copy(), pos, cause, toInventory);
        for (Listener listener : LISTENERS) {
            listener.onLootDrop(event);
        }
        if (event.isCancelled()) {
            return false;
        }
        FabricSkillLoot.deliver(player, level, pos, event.getItem(), event.isToInventory());
        return true;
    }
}
