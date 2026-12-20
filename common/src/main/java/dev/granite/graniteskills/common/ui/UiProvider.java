package dev.granite.graniteskills.common.ui;

import dev.granite.graniteskills.api.skill.Skill;
import dev.granite.graniteskills.common.user.User;

import java.text.NumberFormat;
import java.util.List;

public interface UiProvider {

    ActionBarManager getActionBarManager();

    // Allows ActionBarManager to access boss bar format options
    NumberFormat getFormat(FormatType type);

    void sendActionBar(User user, String message);

    void sendXpBossBar(User user, Skill skill, double currentXp, double levelXp, double xpGained, int level, boolean maxed, double income);

    void sendTitle(User user, String title, String subtitle, int fadeIn, int stay, int fadeOut);

    /**
     * Per-player scoreboard sidebar (Fabric). No-op on platforms without a sidebar implementation.
     */
    default void showGraniteSidebar(User user, String title, String hpLine, String manaLine) {
        showGraniteSidebar(user, new GraniteSidebarContent(title, hpLine, manaLine, List.of()));
    }

    default void showGraniteSidebar(User user, GraniteSidebarContent content) {
    }

  /** Clears Granite-owned sidebar display state for the player. */
    default void hideGraniteSidebar(User user) {
    }

    /** Called on reload/disconnect to drop any server-side sidebar bookkeeping. */
    default void clearAllGraniteSidebars() {
    }

    enum FormatType {

        XP,
        PERCENT,
        MONEY

    }

}
