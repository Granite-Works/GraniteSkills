package dev.granite.graniteskills.fabric.mixin;

import dev.granite.graniteskills.fabric.FabricRespawnDiagnostics;
import dev.granite.graniteskills.fabric.ui.FabricActionBarYieldPackets;
import dev.granite.graniteskills.fabric.ui.FabricSidebarDisplayTracker;
import net.minecraft.network.protocol.Packet;
import net.minecraft.server.network.ServerCommonPacketListenerImpl;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerCommonPacketListenerImpl.class)
public abstract class ServerGamePacketListenerActionBarMixin {

    @Inject(method = "send(Lnet/minecraft/network/protocol/Packet;)V", at = @At("HEAD"))
    private void graniteskills$trackActionBarPacket(Packet<?> packet, CallbackInfo ci) {
        if (!((Object) this instanceof ServerGamePacketListenerImpl game)) {
            return;
        }
        FabricActionBarYieldPackets.onOutgoingPacket(game.player, packet);
        FabricSidebarDisplayTracker.onOutgoingPacket(game.player, packet);
        FabricRespawnDiagnostics.onOutgoingPacket(game.player, packet.getClass().getSimpleName());
    }

    @Inject(
            method = "send(Lnet/minecraft/network/protocol/Packet;Lio/netty/channel/ChannelFutureListener;)V",
            at = @At("HEAD"))
    private void graniteskills$trackActionBarPacketWithListener(
            Packet<?> packet, io.netty.channel.ChannelFutureListener listener, CallbackInfo ci) {
        if (!((Object) this instanceof ServerGamePacketListenerImpl game)) {
            return;
        }
        FabricActionBarYieldPackets.onOutgoingPacket(game.player, packet);
        FabricSidebarDisplayTracker.onOutgoingPacket(game.player, packet);
        FabricRespawnDiagnostics.onOutgoingPacket(game.player, packet.getClass().getSimpleName());
    }
}
