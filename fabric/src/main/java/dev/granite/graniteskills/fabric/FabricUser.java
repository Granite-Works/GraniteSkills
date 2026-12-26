package dev.granite.graniteskills.fabric;

import dev.granite.graniteskills.api.skill.Skill;
import dev.granite.graniteskills.common.user.PermissionJobLimits;
import dev.granite.graniteskills.common.user.PermissionMultipliers;
import dev.granite.graniteskills.common.user.User;
import dev.granite.graniteskills.fabric.item.FabricUserEquipment;
import me.lucko.fabric.api.permissions.v0.Permissions;
import net.kyori.adventure.text.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;
import java.util.UUID;

public final class FabricUser extends User {

    private final FabricGraniteSkills plugin;
    private @Nullable ServerPlayer player;
    private final FabricUserEquipment fabricEquipment = FabricUserEquipment.empty();

    public FabricUser(UUID uuid, @Nullable ServerPlayer player, FabricGraniteSkills plugin) {
        super(uuid, plugin);
        this.player = player;
        this.plugin = plugin;
    }

    public FabricUserEquipment getFabricEquipment() {
        return fabricEquipment;
    }

    /**
     * Live in-world player for UI, messages, and traits. Prefers {@code PlayerList}; heals a stale
     * bound entity after respawn / reconnect / async profile load. Never returns a detached entity.
     */
    public static @Nullable ServerPlayer getPlayer(User user) {
        if (user instanceof FabricUser fu) {
            return fu.currentPlayer();
        }
        return null;
    }

    /** Cached bind only (diagnostics). Prefer {@link #getPlayer(User)}. */
    public @Nullable ServerPlayer boundPlayerRaw() {
        return player;
    }

    /** Points traits, messages, and permission checks at the player who is actually in the world. */
    public void rebind(@Nullable ServerPlayer current) {
        this.player = current;
    }

    private @Nullable ServerPlayer currentPlayer() {
        ServerPlayer listed = null;
        if (plugin.getServer() != null) {
            listed = plugin.getServer().getPlayerList().getPlayer(uuid);
        }
        ServerPlayer resolved = FabricBoundPlayerResolve.forUi(listed, player);
        // Heal when PlayerList has the live entity and the cache still points at a replaced one.
        if (listed != null && player != listed) {
            player = listed;
        }
        return resolved;
    }

    /**
     * Maps dimension keys to Bukkit-style world names where possible for config compatibility.
     */
    public static String worldNameCompat(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel world)) {
            return "world";
        }
        if (world.dimension().equals(Level.OVERWORLD)) {
            return "world";
        }
        return world.dimension().identifier().getPath();
    }

    @Override
    public String getUsername() {
        if (player != null) {
            return player.getName().getString();
        }
        ServerPlayer online = plugin.getServer().getPlayerList().getPlayer(uuid);
        if (online != null) {
            return online.getName().getString();
        }
        return "?";
    }

    @Override
    public void sendMessage(String message) {
        if (message == null || message.isEmpty() || currentPlayer() == null) {
            return;
        }
        sendMessage(plugin.getMessageProvider().stringToComponent(message));
    }

    @Override
    public void sendMessage(Component component) {
        ServerPlayer online = currentPlayer();
        if (online == null || component == null) {
            return;
        }
        online.sendSystemMessage(dev.granite.graniteskills.fabric.text.FabricTextAdapter.toNativeText(
                component, online.level().getServer()));
    }

    @Override
    public double getPermissionMultiplier(@Nullable Skill skill) {
        ServerPlayer online = resolvePlayer();
        if (online == null) {
            return 0.0;
        }
        return PermissionMultipliers.sum(FabricLuckPermsGrants.granted(online), skill);
    }

    @Override
    public boolean hasSkillPermission(Skill skill) {
        ServerPlayer p = resolvePlayer();
        if (p == null) {
            return true;
        }
        // Default true when unset so servers without a permission provider still gain skill XP;
        // LuckPerms (or another provider) can deny specific graniteskills.skill.<name> nodes.
        return Permissions.check(p, "graniteskills.skill." + skill.name().toLowerCase(Locale.ROOT), true);
    }

    @Override
    public void setCommandLocale(Locale locale) {
    }

    @Override
    public int getPermissionJobLimit() {
        ServerPlayer online = resolvePlayer();
        if (online == null) {
            return 0;
        }
        return PermissionJobLimits.highest(FabricLuckPermsGrants.granted(online));
    }

    @Override
    public String getWorld() {
        ServerPlayer online = currentPlayer();
        if (online == null) {
            return "world";
        }
        return worldNameCompat(online);
    }

    @Override
    public boolean hasPermission(String permission) {
        ServerPlayer p = resolvePlayer();
        if (p == null) {
            return false;
        }
        return Permissions.check(p, permission, false);
    }

    @Override
    public boolean canSelectJob(@NotNull Skill skill) {
        ServerPlayer p = resolvePlayer();
        if (p == null) {
            return true;
        }
        String key = skill.getId().getKey();
        String id = skill.getId().toString();
        if (Permissions.check(p, "graniteskills.jobs.block." + key, false)) {
            return false;
        }
        if (Permissions.check(p, "graniteskills.jobs.block." + id, false)) {
            return false;
        }
        return true;
    }

    private @Nullable ServerPlayer resolvePlayer() {
        return currentPlayer();
    }
}
