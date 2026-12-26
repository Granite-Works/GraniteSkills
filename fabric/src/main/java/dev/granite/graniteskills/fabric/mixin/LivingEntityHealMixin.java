package dev.granite.graniteskills.fabric.mixin;

import dev.granite.graniteskills.fabric.ability.FabricAgilityAbilities;
import dev.granite.graniteskills.fabric.ability.FabricEnduranceAbilities;
import dev.granite.graniteskills.fabric.ability.FabricHealingAbilities;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public abstract class LivingEntityHealMixin {

    @ModifyVariable(method = "heal", at = @At("HEAD"), argsOnly = true)
    private float graniteskills$adjustHeal(float amount) {
        if (!((Object) this instanceof ServerPlayer player)) {
            return amount;
        }
        float adjusted = FabricHealingAbilities.adjustHeal(player, amount);
        return FabricEnduranceAbilities.adjustHeal(player, adjusted);
    }

    @Inject(method = "heal", at = @At("RETURN"))
    private void graniteskills$fleetingAfterHeal(float amount, CallbackInfo ci) {
        if (amount > 0f && (Object) this instanceof ServerPlayer player) {
            FabricAgilityAbilities.onPlayerHealed(player);
        }
    }
}
