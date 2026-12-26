package dev.granite.graniteskills.fabric.mixin;

import dev.granite.graniteskills.fabric.FabricSpawnerMobTracker;
import net.minecraft.world.entity.ConversionParams;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Mob.class)
public abstract class MobConvertSpawnerInheritMixin {

    @Inject(
            method = "convertTo(Lnet/minecraft/world/entity/EntityType;Lnet/minecraft/world/entity/ConversionParams;Lnet/minecraft/world/entity/ConversionParams$AfterConversion;)Lnet/minecraft/world/entity/Mob;",
            at = @At("RETURN"))
    private <T extends Mob> void graniteskills$inheritSpawnerOnConvert(
            EntityType<T> type,
            ConversionParams params,
            ConversionParams.AfterConversion<T> afterConversion,
            CallbackInfoReturnable<T> cir) {
        T converted = cir.getReturnValue();
        if (converted != null) {
            Mob self = (Mob) (Object) this;
            FabricSpawnerMobTracker.inheritSpawnerMark(self, converted);
        }
    }

    @Inject(
            method = "convertTo(Lnet/minecraft/world/entity/EntityType;Lnet/minecraft/world/entity/ConversionParams;Lnet/minecraft/world/entity/EntitySpawnReason;Lnet/minecraft/world/entity/ConversionParams$AfterConversion;)Lnet/minecraft/world/entity/Mob;",
            at = @At("RETURN"))
    private <T extends Mob> void graniteskills$inheritSpawnerOnConvertWithReason(
            EntityType<T> type,
            ConversionParams params,
            EntitySpawnReason reason,
            ConversionParams.AfterConversion<T> afterConversion,
            CallbackInfoReturnable<T> cir) {
        T converted = cir.getReturnValue();
        if (converted != null) {
            Mob self = (Mob) (Object) this;
            FabricSpawnerMobTracker.inheritSpawnerMark(self, converted);
        }
    }
}
