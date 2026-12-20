package dev.granite.graniteskills.common.mana;

import dev.granite.graniteskills.common.GraniteSkillsPlugin;
import dev.granite.graniteskills.common.user.User;

/**
 * Shared readiness window contract (mirrors Fabric/Bukkit {@code scheduleUnready} duration of 80 ticks).
 */
public final class ManaAbilityLifecycle {

    /** Ready stance duration in ticks before automatic lower/cancel (4s). */
    public static final int READY_WINDOW_TICKS = 80;

    private ManaAbilityLifecycle() {
    }

    public static void markReady(ManaAbilityData data) {
        data.setReady(true);
        data.setReadyTicksRemaining(READY_WINDOW_TICKS);
    }

    public static void markReady(ManaAbilityData data, User user, GraniteSkillsPlugin plugin) {
        markReady(data);
        if (user != null && plugin != null) {
            plugin.getUiProvider().getActionBarManager().refreshIdleSidebar(user);
        }
    }

    public static void clearReady(ManaAbilityData data) {
        data.setReady(false);
        data.setReadyTicksRemaining(0);
    }

    public static void clearReady(ManaAbilityData data, User user, GraniteSkillsPlugin plugin) {
        clearReady(data);
        if (user != null && plugin != null) {
            plugin.getUiProvider().getActionBarManager().refreshIdleSidebar(user);
        }
    }
}
