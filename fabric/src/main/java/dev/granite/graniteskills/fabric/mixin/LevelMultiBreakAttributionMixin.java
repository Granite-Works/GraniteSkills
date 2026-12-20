package dev.granite.graniteskills.fabric.mixin;

import dev.granite.graniteskills.fabric.FabricExternalMultiBreak;
import dev.granite.graniteskills.fabric.FabricPlayerMultiBreakContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Records player-attributed removals from cluster mods ({@code removeBlock}). */
@Mixin(Level.class)
public abstract class LevelMultiBreakAttributionMixin {

    @Inject(method = "removeBlock(Lnet/minecraft/core/BlockPos;Z)Z", at = @At("HEAD"))
    private void graniteskills$captureStateBeforeRemove(BlockPos pos, boolean move, CallbackInfoReturnable<Boolean> cir) {
        graniteskills$stashRemovalState(pos);
    }

    @Inject(method = "removeBlock(Lnet/minecraft/core/BlockPos;Z)Z", at = @At("RETURN"))
    private void graniteskills$attributeRemoveBlock(BlockPos pos, boolean move, CallbackInfoReturnable<Boolean> cir) {
        graniteskills$attributeSuccessfulRemoval(pos, cir);
    }

    private void graniteskills$stashRemovalState(BlockPos pos) {
        Level level = (Level) (Object) this;
        if (level.isClientSide() || !(level instanceof ServerLevel)) {
            return;
        }
        BlockState state = level.getBlockState(pos);
        if (!state.isAir()) {
            FabricExternalMultiBreak.rememberRemovalState(pos, state);
        }
    }

    private void graniteskills$attributeSuccessfulRemoval(BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        if (!Boolean.TRUE.equals(cir.getReturnValue())) {
            FabricExternalMultiBreak.forgetRemovalState(pos);
            return;
        }
        graniteskills$attributeAt(pos);
        FabricExternalMultiBreak.forgetRemovalState(pos);
    }

    private void graniteskills$attributeAt(BlockPos pos) {
        Level level = (Level) (Object) this;
        if (level.isClientSide() || !(level instanceof ServerLevel server)) {
            return;
        }
        BlockState before = FabricExternalMultiBreak.peekRemovalState(pos);
        if (before == null) {
            before = server.getBlockState(pos);
        }
        ServerPlayer player = FabricPlayerMultiBreakContext.attributingPlayer(server, pos, before);
        if (player == null) {
            player = FabricExternalMultiBreak.attributingPlayerFromChainTail(server, pos, before);
        }
        if (player == null) {
            return;
        }
        FabricExternalMultiBreak.onPlayerBlockBroken(player, server, pos, before);
    }
}
