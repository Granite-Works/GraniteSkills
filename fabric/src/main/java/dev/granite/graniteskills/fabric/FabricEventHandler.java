package dev.granite.graniteskills.fabric;

import dev.granite.graniteskills.api.skill.Skill;
import dev.granite.graniteskills.api.source.XpSource;
import dev.granite.graniteskills.common.config.Option;
import dev.granite.graniteskills.common.event.EventHandler;
import dev.granite.graniteskills.common.user.User;
import dev.granite.graniteskills.common.util.data.Pair;
import dev.granite.graniteskills.fabric.ability.FabricEnchantingAbilities;
import dev.granite.graniteskills.fabric.ability.FabricForgingAbilities;
import dev.granite.graniteskills.fabric.trait.FabricGatheringLuckTraits;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

/**
 * Fires the Fabric listener bus used by Granitelib, then the built-in ability side effects.
 */
public final class FabricEventHandler implements EventHandler {

    @Override
    public void callUserLoadEvent(User user) {
        FabricGraniteSkills plugin = FabricGraniteSkills.getInstance();
        if (plugin != null) {
            detectClientLanguage(plugin, user);
        }
        for (FabricSkillsListeners.Listener listener : FabricSkillsListeners.listeners()) {
            listener.onUserLoad(user);
        }
    }

    @Override
    public void callSkillLevelUpEvent(User user, Skill skill, int level) {
        FabricGraniteSkills plugin = FabricGraniteSkills.getInstance();
        if (plugin != null) {
            var luckTrait = FabricGatheringLuckTraits.traitForSkill(skill);
            if (luckTrait != null) {
                plugin.getStatManager().reload(user, luckTrait);
            }
        }
        for (FabricSkillsListeners.Listener listener : FabricSkillsListeners.listeners()) {
            listener.onSkillLevelUp(user, skill, level);
        }
    }

    @Override
    public Pair<Boolean, Double> callXpGainEvent(User user, Skill skill, @Nullable XpSource source, double amount) {
        boolean cancelled = false;
        FabricGraniteSkills plugin = FabricGraniteSkills.getInstance();
        if (plugin != null && plugin.getAntiAfkManager() instanceof FabricAntiAfkManager antiAfk
                && antiAfk.shouldCancel(user, source)) {
            cancelled = true;
        }
        if (plugin != null && plugin.config().jobSelectionEnabled()
                && plugin.configBoolean(Option.JOBS_SELECTION_DISABLE_UNSELECTED_XP)
                && !user.getJobs().contains(skill)) {
            cancelled = true;
        }
        for (FabricSkillsListeners.Listener listener : FabricSkillsListeners.listeners()) {
            Pair<Boolean, Double> next = listener.onXpGain(user, skill, source, amount);
            if (next != null) {
                cancelled = cancelled || next.first();
                amount = next.second();
            }
        }
        if (!cancelled && plugin != null) {
            FabricEnchantingAbilities.onSkillXp(plugin, user, amount);
            FabricForgingAbilities.onSkillXp(plugin, user, amount);
        }
        return new Pair<>(cancelled, amount);
    }

    /** Bukkit {@code PlayerJoinQuit#detectUserLanguage}: adopt the client language once if it is a loaded language. */
    private static void detectClientLanguage(FabricGraniteSkills plugin, User user) {
        if (!plugin.configBoolean(Option.TRY_DETECT_CLIENT_LANGUAGE) || user.hasLocale()) {
            return;
        }
        ServerPlayer player = FabricUser.getPlayer(user);
        if (player == null) {
            return;
        }
        String language = player.clientInformation().language();
        if (language == null || language.isBlank()) {
            return;
        }
        Locale locale = Locale.forLanguageTag(language.split("_")[0].toLowerCase(Locale.ROOT));
        if (plugin.getMessageProvider().getLoadedLanguages().contains(locale)) {
            user.setLocale(locale);
        }
    }
}
