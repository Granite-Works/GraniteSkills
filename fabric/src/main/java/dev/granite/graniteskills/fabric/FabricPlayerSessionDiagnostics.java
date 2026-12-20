package dev.granite.graniteskills.fabric;

import dev.granite.graniteskills.api.mana.ManaAbility;
import dev.granite.graniteskills.api.skill.Skill;
import dev.granite.graniteskills.common.mana.ManaAbilityData;
import dev.granite.graniteskills.common.ui.ActionBarIdleMode;
import dev.granite.graniteskills.common.ui.ActionBarManager;
import dev.granite.graniteskills.common.user.User;
import dev.granite.graniteskills.fabric.ui.FabricSidebarDisplayTracker;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Instant;

/**
 * Opt-in console/file snapshot for an affected online player: bound vs live entity,
 * sidebar mode/ownership, and mana ability readiness — without resetting profiles.
 */
public final class FabricPlayerSessionDiagnostics {

    private FabricPlayerSessionDiagnostics() {
    }

    public static String buildReport(FabricGraniteSkills plugin, ServerPlayer subject) {
        StringBuilder out = new StringBuilder();
        out.append("graniteskills_session_diag utc=").append(Instant.now()).append('\n');
        out.append("name=").append(subject.getName().getString()).append('\n');
        out.append("uuid=").append(subject.getUUID()).append('\n');
        out.append("subjectEntityId=").append(subject.getId());
        out.append(" identityHash=").append(System.identityHashCode(subject)).append('\n');
        out.append("connection=").append(subject.connection == null ? "null" : "present").append('\n');

        MinecraftServer server = plugin.getServer();
        ServerPlayer listed = server == null ? null : server.getPlayerList().getPlayer(subject.getUUID());
        out.append("playerListEntityId=").append(listed == null ? "null" : listed.getId());
        out.append(" listedSameAsSubject=").append(listed == subject).append('\n');

        User user = plugin.getUserManager().getUser(subject.getUUID());
        if (!(user instanceof FabricUser fabricUser)) {
            out.append("fabricUser=absent\n");
            out.append("menuPath=getUser(uuid)_missing — /skills would warn NO_PROFILE\n");
            return out.toString();
        }
        out.append("fabricUser=present\n");
        ServerPlayer rawBound = fabricUser.boundPlayerRaw();
        out.append("boundRawEntityId=").append(rawBound == null ? "null" : rawBound.getId());
        out.append(" boundRawSameAsSubject=").append(rawBound == subject);
        out.append(" boundStale=").append(FabricBoundPlayerResolve.isStale(listed, rawBound)).append('\n');
        ServerPlayer resolved = FabricUser.getPlayer(user);
        out.append("getPlayerEntityId=").append(resolved == null ? "null" : resolved.getId());
        out.append(" getPlayerSameAsSubject=").append(resolved == subject).append('\n');

        ActionBarIdleMode mode = user.getActionBarIdleMode();
        out.append("idleMode=").append(mode).append('\n');
        out.append("sidebarMayBind=").append(FabricSidebarDisplayTracker.mayBindGraniteDisplay(subject));
        out.append(" displayOwner=").append(FabricSidebarDisplayTracker.owner(subject)).append('\n');

        ActionBarManager bars = plugin.getUiProvider().getActionBarManager();
        out.append("actionBarPaused=").append(bars.isPaused(user));
        out.append(" gainingXp=").append(bars.isGainingXp(user)).append('\n');
        out.append("worldNameUser=").append(user.getWorld());
        out.append(" worldNameLive=").append(FabricUser.worldNameCompat(subject)).append('\n');
        out.append("mana=").append(user.getMana()).append('/').append(user.getMaxMana()).append('\n');

        out.append("manaAbilities:\n");
        for (Skill skill : plugin.getSkillManager().getEnabledSkills()) {
            ManaAbility ability = skill.getManaAbility();
            if (ability == null || !ability.isEnabled()) {
                continue;
            }
            ManaAbilityData data = user.getManaAbilityData(ability);
            int level = user.getManaAbilityLevel(ability);
            out.append("  ")
                    .append(ability.getId().getKey())
                    .append(" skill=")
                    .append(skill.name())
                    .append(" level=")
                    .append(level)
                    .append(" ready=")
                    .append(data.isReady())
                    .append(" activated=")
                    .append(data.isActivated())
                    .append(" cooldown=")
                    .append(data.getCooldown())
                    .append(" readyTicks=")
                    .append(data.getReadyTicksRemaining())
                    .append(" activeTicks=")
                    .append(data.getActiveTicksRemaining())
                    .append('\n');
        }
        out.append("paths=menu:commandServerPlayer+getUser(uuid); sidebar/abilityMsg:FabricUser.getPlayer; abilityInput:eventServerPlayer+getUser(uuid)\n");
        return out.toString();
    }

    public static Path writeReport(FabricGraniteSkills plugin, ServerPlayer subject) throws Exception {
        String text = buildReport(plugin, subject);
        Path dir = plugin.getServer().getServerDirectory().resolve("logs");
        Files.createDirectories(dir);
        Path file = dir.resolve("graniteskills-session-diag-" + subject.getName().getString() + ".txt");
        Files.writeString(file, text, StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
        plugin.logger().info("[SessionDiag]\n" + text);
        return file;
    }
}
