package dev.granite.graniteskills.fabric;

import dev.granite.graniteskills.api.source.SkillSource;
import dev.granite.graniteskills.api.source.type.BlockXpSource;
import dev.granite.graniteskills.common.GraniteSkillsPlugin;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Bukkit {@code BlockInteractions} + {@code BlockLeveler#hasSkippableMeta}: skip repeat interact XP after
 * bone meal or manual cauldron fill.
 */
public final class FabricBlockInteractMarks {

    private static final Set<String> FERTILIZED = ConcurrentHashMap.newKeySet();
    private static final Set<String> FILLED_MANUALLY = ConcurrentHashMap.newKeySet();

    private FabricBlockInteractMarks() {
    }

    public static void onBoneMealApplied(GraniteSkillsPlugin plugin, ServerLevel level, BlockPos pos, BlockState state) {
        SkillSource<BlockXpSource> source = sourceByMaterialOnly(plugin, state);
        if (source == null || source.source().allowBoneMeal()) {
            return;
        }
        FERTILIZED.add(key(level, pos));
    }

    public static void markManualCauldronFill(ServerLevel level, BlockPos pos) {
        FILLED_MANUALLY.add(key(level, pos));
    }

    public static boolean shouldSkipInteract(
            GraniteSkillsPlugin plugin, ServerLevel level, BlockPos pos, BlockState state, ItemStack stack) {
        if (FERTILIZED.contains(key(level, pos))) {
            return true;
        }
        String k = key(level, pos);
        if (!FILLED_MANUALLY.contains(k)) {
            return false;
        }
        boolean emptyLeveler = cauldronWouldEmpty(state, stack);
        if (emptyLeveler) {
            FILLED_MANUALLY.remove(k);
        }
        return true;
    }

    private static boolean cauldronWouldEmpty(BlockState state, ItemStack stack) {
        if (!(state.getBlock() instanceof LayeredCauldronBlock)) {
            return false;
        }
        int level = state.getValue(LayeredCauldronBlock.LEVEL);
        if (stack.is(Items.BUCKET) && level >= LayeredCauldronBlock.MAX_FILL_LEVEL) {
            return true;
        }
        return stack.is(Items.GLASS_BOTTLE) && level == 1;
    }

    public static boolean isManualCauldronFillInteraction(BlockState state, ItemStack stack) {
        String path = BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
        if (!path.contains("cauldron") && !(state.getBlock() instanceof LayeredCauldronBlock)) {
            return false;
        }
        return stack.is(Items.WATER_BUCKET) || stack.is(Items.LAVA_BUCKET) || stack.is(Items.POWDER_SNOW_BUCKET)
                || stack.is(Items.POTION);
    }

    private static SkillSource<BlockXpSource> sourceByMaterialOnly(GraniteSkillsPlugin plugin, BlockState state) {
        String path = BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
        for (SkillSource<BlockXpSource> entry : plugin.getSkillManager().getSourcesOfType(BlockXpSource.class)) {
            for (String blockName : entry.source().getBlocks()) {
                if (blockName != null && blockName.equalsIgnoreCase(path)) {
                    return entry;
                }
            }
        }
        return null;
    }

    private static String key(ServerLevel level, BlockPos pos) {
        Identifier dim = level.dimension().identifier();
        return dim + ":" + pos.asLong();
    }
}
