package dev.granite.graniteskills.fabric.trait;

import dev.granite.graniteskills.api.trait.Traits;
import dev.granite.graniteskills.common.user.User;
import dev.granite.graniteskills.fabric.FabricGraniteSkills;
import dev.granite.graniteskills.fabric.FabricUser;
import dev.granite.graniteskills.fabric.loot.FabricLootDropCause;
import dev.granite.graniteskills.fabric.loot.FabricLootDropHook;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

public final class FabricDoubleDrop {

    private FabricDoubleDrop() {
    }

    public static void tryDuplicate(FabricGraniteSkills plugin, ServerPlayer player, ServerLevel level,
            BlockPos pos, BlockState state, boolean playerPlaced) {
        if (!Traits.DOUBLE_DROP.isEnabled() || plugin == null) {
            return;
        }
        if (playerPlaced) {
            return;
        }
        if (player.getAbilities().instabuild) {
            return;
        }
        String worldName = FabricUser.worldNameCompat(player);
        if (plugin.getWorldManager().isBlockedWorld(worldName) || plugin.getWorldManager().isDisabledWorld(worldName)) {
            return;
        }
        if (!isWhitelisted(state)) {
            return;
        }
        User user = plugin.getUserManager().getUser(player.getUUID());
        if (user == null) {
            return;
        }
        double percentChance = user.getEffectiveTraitLevel(Traits.DOUBLE_DROP);
        double maxPercent = Traits.DOUBLE_DROP.optionDouble("max_percent", 100);
        if (percentChance > maxPercent) {
            percentChance = maxPercent;
        }
        double chance = percentChance / 100.0;
        if (player.getRandom().nextDouble() >= chance) {
            return;
        }
        ItemStack tool = player.getMainHandItem();
        boolean silk = silkTouchLevel(level, tool) > 0;
        boolean toInventory = plugin.getFabricLootManager().toInventory(tool);
        List<ItemStack> drops = Block.getDrops(state, level, pos, null, player, tool);
        for (ItemStack item : drops) {
            ItemStack itemToDrop;
            if (silk) {
                if (state.is(Blocks.STONE)) {
                    itemToDrop = new ItemStack(Blocks.STONE);
                } else if (state.is(Blocks.GRASS_BLOCK)) {
                    itemToDrop = new ItemStack(Blocks.GRASS_BLOCK);
                } else {
                    itemToDrop = item.copy();
                }
            } else {
                itemToDrop = item.copy();
            }
            FabricLootDropHook.deliver(plugin, player, level, pos, user, itemToDrop,
                    FabricLootDropCause.LUCK_DOUBLE_DROP, toInventory);
        }
    }

    private static int silkTouchLevel(ServerLevel world, ItemStack stack) {
        ItemEnchantments c = stack.get(DataComponents.ENCHANTMENTS);
        if (c == null || c.isEmpty()) {
            return 0;
        }
        return world.registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
                .get(Enchantments.SILK_TOUCH)
                .map(c::getLevel)
                .orElse(0);
    }

    private static boolean isWhitelisted(BlockState state) {
        return state.is(Blocks.STONE) || state.is(Blocks.COBBLESTONE) || state.is(Blocks.SAND) || state.is(Blocks.GRAVEL)
                || state.is(Blocks.DIRT) || state.is(Blocks.GRASS_BLOCK) || state.is(Blocks.ANDESITE)
                || state.is(Blocks.DIORITE) || state.is(Blocks.GRANITE);
    }
}
