package dev.granite.graniteskills.fabric.mixin;

import dev.granite.graniteskills.fabric.FabricSpawnerMobTracker;
import net.minecraft.world.entity.monster.cubemob.AbstractCubeMob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractCubeMob.class)
public abstract class AbstractCubeMobSpawnerInheritMixin {

    @Inject(method = "setUpSplitCube", at = @At("RETURN"))
    private void graniteskills$inheritSpawnerOnSplit(AbstractCubeMob child, int size, float x, float z, CallbackInfo ci) {
        AbstractCubeMob self = (AbstractCubeMob) (Object) this;
        FabricSpawnerMobTracker.inheritSpawnerMark(self, child);
    }
}
