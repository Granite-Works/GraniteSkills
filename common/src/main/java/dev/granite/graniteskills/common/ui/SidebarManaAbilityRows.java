package dev.granite.graniteskills.common.ui;

import dev.granite.graniteskills.api.mana.ManaAbilities;
import dev.granite.graniteskills.api.mana.ManaAbility;
import dev.granite.graniteskills.common.GraniteSkillsPlugin;
import dev.granite.graniteskills.common.mana.ManaAbilityData;
import dev.granite.graniteskills.common.message.MessageKey;
import dev.granite.graniteskills.common.message.type.SidebarMessage;
import dev.granite.graniteskills.common.user.User;
import dev.granite.graniteskills.common.util.text.TextUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Builds mana-ability sidebar rows from live {@link ManaAbilityData} for every registered {@link ManaAbilities} entry. */
public final class SidebarManaAbilityRows {

    public static final String FALLBACK_SPACER = " ";
    public static final String FALLBACK_ABILITY_READIED =
            "<light_purple>{name}<gray> · <gray>Readied · {seconds}s";
    public static final String FALLBACK_ABILITY_ACTIVE =
            "<light_purple>{name}<gray> · <green>{seconds}s left";
    public static final String FALLBACK_ABILITY_COOLDOWN =
            "<light_purple>{name}<gray> · <gray>Ready in {seconds}s";

    enum Phase {
        READIED,
        ACTIVE,
        COOLDOWN
    }

    private SidebarManaAbilityRows() {
    }

    /** True while any unlocked mana ability has a visible lifecycle row (Smart sidebar hold). */
    public static boolean holdsSmartWindow(GraniteSkillsPlugin plugin, User user) {
        for (ManaAbilities ability : ManaAbilities.values()) {
            if (!ability.isEnabled() || user.getManaAbilityLevel(ability) <= 0) {
                continue;
            }
            if (phase(user.getManaAbilityData(ability)) != null) {
                return true;
            }
        }
        return false;
    }

    public static List<String> buildRows(GraniteSkillsPlugin plugin, User user, Locale locale) {
        List<String> rows = new ArrayList<>();
        for (ManaAbilities ability : ManaAbilities.values()) {
            if (!ability.isEnabled() || user.getManaAbilityLevel(ability) <= 0) {
                continue;
            }
            String row = rowForAbility(plugin, user, locale, ability);
            if (row != null) {
                rows.add(row);
            }
        }
        return rows;
    }

    public static Phase phase(ManaAbilityData data) {
        if (data.isActivated() && data.getActiveTicksRemaining() > 0) {
            return Phase.ACTIVE;
        }
        if (!data.isActivated() && data.getCooldown() > 0) {
            return Phase.COOLDOWN;
        }
        if (data.isReady() && !data.isActivated() && data.getReadyTicksRemaining() > 0) {
            return Phase.READIED;
        }
        return null;
    }

    private static String rowForAbility(
            GraniteSkillsPlugin plugin, User user, Locale locale, ManaAbility ability) {
        ManaAbilityData data = user.getManaAbilityData(ability);
        Phase phase = phase(data);
        if (phase == null) {
            return null;
        }
        String name = ability.getDisplayName(locale, true);
        return switch (phase) {
            case ACTIVE -> {
                int seconds = ticksToSeconds(data.getActiveTicksRemaining());
                String template =
                        sidebarTemplate(
                                plugin, SidebarMessage.ABILITY_ACTIVE, locale, FALLBACK_ABILITY_ACTIVE);
                yield TextUtil.replace(template, "{name}", name, "{seconds}", String.valueOf(seconds));
            }
            case COOLDOWN -> {
                int seconds = ticksToSeconds(data.getCooldown());
                String template =
                        sidebarTemplate(
                                plugin, SidebarMessage.ABILITY_COOLDOWN, locale, FALLBACK_ABILITY_COOLDOWN);
                yield TextUtil.replace(template, "{name}", name, "{seconds}", String.valueOf(seconds));
            }
            case READIED -> {
                int seconds = ticksToSeconds(data.getReadyTicksRemaining());
                String template =
                        sidebarTemplate(
                                plugin, SidebarMessage.ABILITY_READIED, locale, FALLBACK_ABILITY_READIED);
                yield TextUtil.replace(template, "{name}", name, "{seconds}", String.valueOf(seconds));
            }
        };
    }

    private static int ticksToSeconds(int ticks) {
        return (ticks + 19) / 20;
    }

    private static String sidebarTemplate(
            GraniteSkillsPlugin plugin, SidebarMessage key, Locale locale, String fallback) {
        String raw = plugin.getMessageProvider().getRaw(key, locale);
        if (key == SidebarMessage.ABILITY_COOLDOWN
                && (raw == null || raw.isEmpty() || raw.equals(key.getPath()))) {
            String legacy = plugin.getMessageProvider().getRaw(MessageKey.of("sidebar.ability_ready"), locale);
            if (legacy != null && !legacy.isEmpty() && !legacy.equals("sidebar.ability_ready")) {
                raw = legacy;
            }
        }
        if (raw == null || raw.isEmpty() || raw.equals(key.getPath())) {
            return fallback;
        }
        return raw;
    }
}
