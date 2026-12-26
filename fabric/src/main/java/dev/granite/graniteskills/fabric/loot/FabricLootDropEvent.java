package dev.granite.graniteskills.fabric.loot;

import dev.granite.graniteskills.common.user.User;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/** Mutable payload passed to {@link FabricLootDropHook} listeners. */
public final class FabricLootDropEvent {

    private final ServerPlayer player;
    private final User user;
    private ItemStack item;
    private BlockPos position;
    private final FabricLootDropCause cause;
    private boolean toInventory;
    private boolean cancelled;

    public FabricLootDropEvent(ServerPlayer player, User user, ItemStack item, BlockPos position,
            FabricLootDropCause cause, boolean toInventory) {
        this.player = player;
        this.user = user;
        this.item = item;
        this.position = position;
        this.cause = cause;
        this.toInventory = toInventory;
    }

    public ServerPlayer getPlayer() {
        return player;
    }

    public User getUser() {
        return user;
    }

    public ItemStack getItem() {
        return item;
    }

    public FabricLootDropEvent setItem(ItemStack item) {
        this.item = item;
        return this;
    }

    public BlockPos getPosition() {
        return position;
    }

    public FabricLootDropEvent setPosition(BlockPos position) {
        this.position = position;
        return this;
    }

    public FabricLootDropCause getCause() {
        return cause;
    }

    public boolean isToInventory() {
        return toInventory;
    }

    public void setToInventory(boolean toInventory) {
        this.toInventory = toInventory;
    }

    public boolean isCancelled() {
        return cancelled;
    }

    public void setCancelled(boolean cancelled) {
        this.cancelled = cancelled;
    }
}
