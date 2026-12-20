package dev.granite.graniteskills.fabric.mixin;

import dev.granite.graniteskills.fabric.FabricRespawnDiagnostics;
import net.minecraft.network.protocol.game.ServerboundClientCommandPacket;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerGamePacketListenerImpl.class)
public abstract class ServerGamePacketListenerRespawnDiagMixin {

    @Inject(method = "handleClientCommand", at = @At("HEAD"))
    private void graniteskills$diagClientCommandEnter(ServerboundClientCommandPacket packet, CallbackInfo ci) {
        if (!FabricRespawnDiagnostics.isEnabled()) {
            return;
        }
        ServerGamePacketListenerImpl self = (ServerGamePacketListenerImpl) (Object) this;
        String action = packet.getAction() == null ? "?" : packet.getAction().name();
        FabricRespawnDiagnostics.onClientCommand(self.player, action, "enter");
    }

    @Inject(method = "handleClientCommand", at = @At("RETURN"))
    private void graniteskills$diagClientCommandReturn(ServerboundClientCommandPacket packet, CallbackInfo ci) {
        if (!FabricRespawnDiagnostics.isEnabled()) {
            return;
        }
        ServerGamePacketListenerImpl self = (ServerGamePacketListenerImpl) (Object) this;
        String action = packet.getAction() == null ? "?" : packet.getAction().name();
        FabricRespawnDiagnostics.onClientCommand(self.player, action, "exit");
        FabricRespawnDiagnostics.line(
                self.player,
                "respawn_client_command_result",
                "action",
                action,
                "health",
                self.player.getHealth(),
                "deadOrDying",
                self.player.isDeadOrDying());
    }
}
