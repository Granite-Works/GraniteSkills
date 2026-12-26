package dev.granite.graniteskills.fabric.mixin;

import dev.granite.graniteskills.fabric.FabricBlockInteractMarks;
import dev.granite.graniteskills.fabric.FabricGraniteSkills;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.BonemealSource;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BonemealableBlock.class)
public interface BonemealableBlockMixin {

    @Inject(method = "performBonemeal", at = @At("HEAD"))
    private void graniteskills$markFertilized(
            ServerLevel level,
            RandomSource random,
            BlockPos pos,
            BlockState state,
            BonemealSource source,
            CallbackInfo ci) {
        FabricGraniteSkills plugin = FabricGraniteSkills.getInstance();
        if (plugin != null && !level.isClientSide()) {
            FabricBlockInteractMarks.onBoneMealApplied(plugin, level, pos, state);
        }
    }
}
