package dev.granite.graniteskills.fabric.ui;

import dev.granite.graniteskills.common.user.User;
import dev.granite.graniteskills.fabric.FabricGraniteSkills;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundSetActionBarTextPacket;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import net.minecraft.server.level.ServerPlayer;

/**
 * Observes outbound action-bar traffic on all known 26.3 routes ({@code sendOverlayMessage},
 * {@link ClientboundSetActionBarTextPacket}, overlay {@link ClientboundSystemChatPacket}).
 * Other mods do not declare display duration on the wire; {@link dev.granite.graniteskills.common.ui.ActionBarManager}
 * uses the vanilla overlay hold ({@link ActionBarManager#VANILLA_OVERLAY_MESSAGE_TICKS}) after the last
 * non-empty message (and ends immediately on explicit clears).
 */
public final class FabricActionBarYieldPackets {

    private FabricActionBarYieldPackets() {
    }

    public static void onOverlayMessage(ServerPlayer player, Component message) {
        if (FabricActionBarOverlayContext.isGraniteOwned()) {
            return;
        }
        relay(player, message == null ? "" : message.getString());
    }

    public static void onOutgoingPacket(ServerPlayer player, Packet<?> packet) {
        if (FabricActionBarOverlayContext.isGraniteOwned() || player == null) {
            return;
        }
        if (packet instanceof ClientboundSetActionBarTextPacket actionBar) {
            Component text = actionBar.text();
            relay(player, text == null ? "" : text.getString());
            return;
        }
        if (packet instanceof ClientboundSystemChatPacket system && system.overlay()) {
            Component content = system.content();
            relay(player, content == null ? "" : content.getString());
        }
    }

    private static void relay(ServerPlayer player, String text) {
        FabricGraniteSkills plugin = FabricGraniteSkills.getInstance();
        if (plugin == null) {
            return;
        }
        User user = plugin.getUserManager().getUser(player.getUUID());
        if (user == null) {
            return;
        }
        if (text == null || text.isBlank()) {
            plugin.getUiProvider().getActionBarManager().noteExternalOverlayClear(user);
        } else {
            plugin.getUiProvider().getActionBarManager().noteExternalOverlayContent(user);
        }
    }
}
