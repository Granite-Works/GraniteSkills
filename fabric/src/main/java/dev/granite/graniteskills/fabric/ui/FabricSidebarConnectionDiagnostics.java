package dev.granite.graniteskills.fabric.ui;

import dev.granite.graniteskills.common.ui.ActionBarIdleMode;
import dev.granite.graniteskills.common.user.User;
import dev.granite.graniteskills.fabric.FabricGraniteSkills;
import dev.granite.graniteskills.fabric.FabricUser;
import net.minecraft.server.level.ServerPlayer;

/** Bounded per-connection sidebar diagnostics (no profile mutation). */
public final class FabricSidebarConnectionDiagnostics {

    private FabricSidebarConnectionDiagnostics() {
    }

    public static String snapshot(ServerPlayer player) {
        if (player == null) {
            return "player=null";
        }
        User user = FabricGraniteSkills.getInstance().getUserManager().getUser(player.getUUID());
        ActionBarIdleMode mode = user == null ? null : user.getActionBarIdleMode();
        FabricSidebarDisplayTracker.SidebarConnectionState state =
                FabricSidebarDisplayTracker.connectionState(player.getUUID());
        return "[SidebarDiag] uuid="
                + player.getUUID()
                + " name="
                + player.getName().getString()
                + " idle_mode="
                + (mode == null ? "?" : mode)
                + " display_owner="
                + FabricSidebarDisplayTracker.owner(player)
                + " last_sidebar_objective="
                + state.lastSidebarObjective()
                + " last_sidebar_at_tick="
                + state.lastSidebarPacketTick()
                + " objectives_seen="
                + state.objectiveCreateCount()
                + " objective_removals_seen="
                + state.objectiveRemoveCount()
                + " may_bind="
                + FabricSidebarDisplayTracker.mayBindGraniteDisplay(player);
    }

    public static void logIfSidebarRefreshBlocked(User user, String trigger) {
        ServerPlayer player = FabricUser.getPlayer(user);
        if (player == null) {
            return;
        }
        if (user.getActionBarIdleMode() == ActionBarIdleMode.OFF) {
            return;
        }
        if (!FabricSidebarDisplayTracker.mayBindGraniteDisplay(player)) {
            FabricGraniteSkills.getInstance()
                    .logger()
                    .info(snapshot(player) + " trigger=" + trigger + " reason=foreign_display_owner");
        }
    }
}
