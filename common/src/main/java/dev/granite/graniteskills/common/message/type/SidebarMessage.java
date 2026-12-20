package dev.granite.graniteskills.common.message.type;

import dev.granite.graniteskills.common.message.MessageKey;

import java.util.Locale;

/** Compact scoreboard sidebar copy (health/mana). */
public enum SidebarMessage implements MessageKey {
    TITLE,
    HP,
    MANA,
    SPACER,
    ABILITY_READIED,
    ABILITY_ACTIVE,
    ABILITY_COOLDOWN;

    @Override
    public String getPath() {
        return "sidebar." + name().toLowerCase(Locale.ROOT);
    }
}
