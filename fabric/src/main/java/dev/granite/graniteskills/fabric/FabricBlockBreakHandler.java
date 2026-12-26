package dev.granite.graniteskills.fabric;

import dev.granite.graniteskills.api.skill.Skill;
import dev.granite.graniteskills.api.source.SkillSource;
import dev.granite.graniteskills.api.source.type.BlockXpSource;
import dev.granite.graniteskills.common.config.Option;
import dev.granite.graniteskills.common.source.SourceTypes;
import dev.granite.graniteskills.common.user.User;
import dev.granite.graniteskills.fabric.region.FabricPlacedBlocks;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

public final class FabricBlockBreakHandler {

    private static final Identifier PHASE_PREPARE_MULTIBREAK =
            Identifier.fromNamespaceAndPath("graniteskills", "prepare_multibreak");

    private FabricBlockBreakHandler() {
    }

    public static void register(FabricGraniteSkills plugin) {
        PlayerBlockBreakEvents.BEFORE.addPhaseOrdering(PHASE_PREPARE_MULTIBREAK, Event.DEFAULT_PHASE);
        PlayerBlockBreakEvents.BEFORE.register(PHASE_PREPARE_MULTIBREAK, (world, player, pos, state, blockEntity) -> {
            if (!world.isClientSide() && player instanceof ServerPlayer sp && world instanceof ServerLevel sw
                    && !state.isAir()
                    && findBreakSource(plugin, state) != null) {
                FabricExternalMultiBreak.rememberRemovalState(pos, state);
                FabricExternalMultiBreak.preparePreBreakSnapshot(plugin, sp, sw, pos, state);
            }
            return true;
        });
        PlayerBlockBreakEvents.AFTER.register((world, player, pos, state, blockEntity) -> {
            if (world.isClientSide() || !(player instanceof ServerPlayer sp) || !(world instanceof ServerLevel sw)) {
                return;
            }
            BlockState breakState = resolveBreakState(sw, pos, state);
            FabricExternalMultiBreak.onPlayerBlockBroken(sp, sw, pos, breakState);
            boolean placed = FabricPlacedBlocks.isPlaced(sw, pos);
            dev.granite.graniteskills.fabric.region.FabricPlacedBlocks.clear(sw, pos);
            dev.granite.graniteskills.fabric.trait.FabricDoubleDrop.tryDuplicate(plugin, sp, sw, pos, breakState, placed);
            SkillSource<BlockXpSource> match = findBreakSource(plugin, breakState);
            if (match == null) {
                return;
            }
            BlockXpSource xpSource = match.source();
            Skill skill = match.skill();
            if (FabricXpHandlerUtil.shouldBlockXp(plugin, sp, skill, SourceTypes.BLOCK)) {
                return;
            }
            if (!FabricXpAwardGuard.claim(sp.getUUID(), xpSource.getId().toString(), pos,
                    sw.dimension().identifier().toString(), "break")) {
                return;
            }
            User user = plugin.getUserManager().getUser(sp.getUUID());
            if (user == null) {
                return;
            }
            if (xpSource.checkReplace()
                    && plugin.configBoolean(Option.CHECK_BLOCK_REPLACE_ENABLED)
                    && placed) {
                var mining = plugin.getAbilityManager().getAbilityImpl(
                        dev.granite.graniteskills.fabric.ability.FabricMiningAbilities.class);
                if (mining.dropsMineralDirectly(breakState)) {
                    FabricInteractGatheringLuck.tryApply(plugin, sp, user, skill, xpSource, sw, pos, breakState);
                }
                return;
            }
            double blocksMult = FabricBlockLevelerHelper.getBlocksBroken(sw, pos, breakState, xpSource, plugin);
            double xp = FabricBlockStateMatcher.awardedBreakXp(breakState, xpSource) * blocksMult;
            FabricExternalMultiBreak.Operation veinOp = FabricExternalMultiBreak.findOperationForPos(sp, sw, pos);
            if (veinOp != null) {
                var gain = plugin.getLevelManager().addXpWithoutNotification(user, skill, xpSource, xp);
                FabricExternalMultiBreak.accumulateVeinNotification(veinOp, skill, gain);
            } else {
                plugin.getLevelManager().addXp(user, skill, xpSource, xp);
            }
            FabricExternalMultiBreak.markBreakAwarded(sp, sw, pos);
            FabricExternalMultiBreak.onAwardedBreak(plugin, sp, sw, pos, breakState);
            FabricInteractGatheringLuck.tryApply(plugin, sp, user, skill, xpSource, sw, pos, breakState);
            dev.granite.graniteskills.fabric.loot.FabricSkillLoot.tryRoll(plugin, sp, sw, pos, user, skill, xpSource);
        });
    }

    private static BlockState resolveBreakState(ServerLevel world, BlockPos pos, BlockState eventState) {
        BlockState remembered = FabricExternalMultiBreak.peekRemovalState(pos);
        if (remembered != null && !remembered.isAir()) {
            return remembered;
        }
        if (eventState != null && !eventState.isAir()) {
            return eventState;
        }
        return world.getBlockState(pos);
    }

    static SkillSource<BlockXpSource> findBreakSource(FabricGraniteSkills plugin, BlockState state) {
        String path = BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
        for (SkillSource<BlockXpSource> entry : plugin.getSkillManager().getSourcesOfType(BlockXpSource.class)) {
            BlockXpSource source = entry.source();
            if (!List.of(source.getTriggers()).contains(BlockXpSource.BlockTriggers.BREAK)) {
                continue;
            }
            boolean blockOk = false;
            for (String blockName : source.getBlocks()) {
                if (blockName != null && blockName.equalsIgnoreCase(path)) {
                    blockOk = true;
                    break;
                }
            }
            if (!blockOk) {
                continue;
            }
            BlockXpSource.BlockXpSourceState[] states = source.getStates();
            if (states != null && states.length > 0) {
                if (!FabricBlockStateMatcher.matchesStates(state, states)) {
                    continue;
                }
            }
            return entry;
        }
        return null;
    }
}
