package dev.granite.graniteskills.fabric.mixin;

import dev.granite.graniteskills.fabric.FabricRespawnDiagnostics;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class LivingEntityRespawnDiagMixin {

    @Inject(
            method = "hurtServer(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/damagesource/DamageSource;F)Z",
            at = @At("RETURN"))
    private void graniteskills$diagHurtReturn(
            ServerLevel level, DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        if (!FabricRespawnDiagnostics.isEnabled() || !cir.getReturnValueZ()) {
            return;
        }
        LivingEntity self = (LivingEntity) (Object) this;
        if (!(self instanceof ServerPlayer player)) {
            return;
        }
        float health = player.getHealth();
        if (health <= 0f || player.isDeadOrDying()) {
            FabricRespawnDiagnostics.line(
                    player,
                    "hurt_fatal_or_dying",
                    "damage",
                    amount,
                    "health",
                    health,
                    "cause",
                    source.typeHolder().unwrapKey().map(k -> k.identifier().toString()).orElse("?"));
        }
    }

    @Inject(method = "die(Lnet/minecraft/world/damagesource/DamageSource;)V", at = @At("HEAD"))
    private void graniteskills$diagDieEnter(DamageSource source, CallbackInfo ci) {
        if (!FabricRespawnDiagnostics.isEnabled()) {
            return;
        }
        LivingEntity self = (LivingEntity) (Object) this;
        if (!(self instanceof ServerPlayer player)) {
            return;
        }
        FabricRespawnDiagnostics.line(
                player,
                "die_enter",
                "health",
                player.getHealth(),
                "cause",
                source.typeHolder().unwrapKey().map(k -> k.identifier().toString()).orElse("?"));
        FabricRespawnDiagnostics.watchPackets(player);
    }

    @Inject(method = "die(Lnet/minecraft/world/damagesource/DamageSource;)V", at = @At("RETURN"))
    private void graniteskills$diagDieExit(DamageSource source, CallbackInfo ci) {
        if (!FabricRespawnDiagnostics.isEnabled()) {
            return;
        }
        LivingEntity self = (LivingEntity) (Object) this;
        if (!(self instanceof ServerPlayer player)) {
            return;
        }
        FabricRespawnDiagnostics.line(
                player,
                "die_exit",
                "health",
                player.getHealth(),
                "deadOrDying",
                player.isDeadOrDying());
    }
}
