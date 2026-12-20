package dev.granite.graniteskills.fabric;

import dev.granite.graniteskills.common.ui.ActionBarIdleMode;
import dev.granite.graniteskills.common.user.User;
import dev.granite.graniteskills.fabric.ui.FabricSidebarDisplayTracker;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.server.level.ServerPlayer;

/** Join/load hooks so per-player sidebar display binding stays correct. */
public final class FabricSidebarLifecycle {

    private FabricSidebarLifecycle() {
    }

    public static void register(FabricGraniteSkills plugin) {
        FabricSkillsListeners.register(
                new FabricSkillsListeners.Listener() {
                    @Override
                    public void onUserLoad(User user) {
                        // Async profile load can construct FabricUser with a PlayerRef captured at join
                        // start; rebind to the live PlayerList entry before any sidebar packets.
                        ServerPlayer listed =
                                plugin.getServer() == null
                                        ? null
                                        : plugin.getServer().getPlayerList().getPlayer(user.getUuid());
                        if (listed != null) {
                            FabricPlayerLifecycle.refreshOnlineUser(plugin, listed);
                            FabricSidebarDisplayTracker.drop(listed);
                            FabricSidebarDisplayTracker.recoverStaleForeignIfNeeded(listed);
                        }
                        if (user.getActionBarIdleMode() != ActionBarIdleMode.OFF) {
                            plugin.getUiProvider().getActionBarManager().refreshIdleSidebar(user);
                        }
                    }
                });
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            ServerPlayer player = handler.player;
            // Ensure sidebar/ability messaging use this connection even when the User was kept across reconnect.
            if (plugin.getUserManager().hasUser(player.getUUID())) {
                FabricPlayerLifecycle.refreshOnlineUser(plugin, player);
            }
            FabricSidebarDisplayTracker.drop(player);
            FabricSidebarDisplayTracker.recoverStaleForeignIfNeeded(player);
            User user = plugin.getUserManager().getUser(player.getUUID());
            if (user != null && user.getActionBarIdleMode() != ActionBarIdleMode.OFF) {
                plugin.getUiProvider().getActionBarManager().refreshIdleSidebar(user);
            }
        });
    }
}
