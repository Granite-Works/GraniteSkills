package dev.granite.graniteskills.fabric.mixin;

import dev.granite.graniteskills.fabric.ui.FabricActionBarYieldPackets;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerPlayer.class)
public abstract class ServerPlayerOverlayYieldMixin {

    @Inject(method = "sendOverlayMessage", at = @At("HEAD"))
    private void graniteskills$yieldIdleOnExternalOverlay(Component message, CallbackInfo ci) {
        ServerPlayer self = (ServerPlayer) (Object) this;
        FabricActionBarYieldPackets.onOverlayMessage(self, message);
    }
}
