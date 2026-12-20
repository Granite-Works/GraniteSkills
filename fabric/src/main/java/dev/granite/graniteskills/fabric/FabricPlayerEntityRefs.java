package dev.granite.graniteskills.fabric;

import dev.granite.graniteskills.common.user.User;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.UUID;

/** Resolves the current in-world {@link ServerPlayer} for a UUID (respawn replaces the entity). */
public final class FabricPlayerEntityRefs {

    private FabricPlayerEntityRefs() {
    }

    public static ServerPlayer livePlayer(FabricGraniteSkills plugin, ServerPlayer ref) {
        if (plugin == null || ref == null) {
            return null;
        }
        return livePlayer(plugin, ref.getUUID());
    }

    public static ServerPlayer livePlayer(FabricGraniteSkills plugin, UUID playerId) {
        if (plugin == null || playerId == null) {
            return null;
        }
        MinecraftServer server = plugin.getServer();
        if (server == null) {
            return null;
        }
        ServerPlayer online = server.getPlayerList().getPlayer(playerId);
        if (online != null && online.isAlive()) {
            return online;
        }
        User user = plugin.getUserManager().getUser(playerId);
        if (user instanceof FabricUser fabricUser) {
            ServerPlayer bound = FabricUser.getPlayer(fabricUser);
            if (bound != null && bound.isAlive()) {
                return bound;
            }
        }
        return null;
    }
}
