package dev.granite.graniteskills.fabric.mixin;

import dev.granite.graniteskills.fabric.FabricBlockInteractMarks;
import dev.granite.graniteskills.fabric.FabricGraniteSkills;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BoneMealItem;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Marks blocks fertilized for interact XP skip (Bukkit {@code BlockFertilizeEvent}).
 * Replaces {@code BonemealableBlockMixin}, which fails to apply on MC 26.3 interface bytecode.
 */
@Mixin(BoneMealItem.class)
public class BoneMealItemInteractMarkMixin {

    @Inject(method = "useOn", at = @At("RETURN"))
    private void graniteskills$markFertilized(UseOnContext context, CallbackInfoReturnable<InteractionResult> cir) {
        InteractionResult result = cir.getReturnValue();
        if (result == InteractionResult.PASS || context.getLevel().isClientSide()) {
            return;
        }
        if (!result.consumesAction()) {
            return;
        }
        FabricGraniteSkills plugin = FabricGraniteSkills.getInstance();
        if (plugin == null || !(context.getLevel() instanceof ServerLevel level)) {
            return;
        }
        var pos = context.getClickedPos();
        BlockState state = level.getBlockState(pos);
        FabricBlockInteractMarks.onBoneMealApplied(plugin, level, pos, state);
    }
}
