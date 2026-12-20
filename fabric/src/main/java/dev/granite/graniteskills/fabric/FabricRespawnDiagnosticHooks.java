package dev.granite.graniteskills.fabric;

import dev.granite.graniteskills.common.user.User;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.minecraft.server.level.ServerPlayer;

/**
 * Fabric event hooks for bounded death/respawn diagnostics (in addition to mixins).
 */
public final class FabricRespawnDiagnosticHooks {

    private FabricRespawnDiagnosticHooks() {}

    public static void register(FabricGraniteSkills plugin) {
        ServerLivingEntityEvents.ALLOW_DEATH.register((entity, damageSource, damageAmount) -> {
            if (!(entity instanceof ServerPlayer player)) {
                return true;
            }
            FabricRespawnDiagnostics.line(
                    player,
                    "allow_death_enter",
                    "damage",
                    damageAmount,
                    "health",
                    player.getHealth(),
                    "cause",
                    damageSource.typeHolder().unwrapKey().map(k -> k.identifier().toString()).orElse("?"));
            return true;
        });

        ServerLivingEntityEvents.AFTER_DEATH.register((entity, damageSource) -> {
            if (!(entity instanceof ServerPlayer player)) {
                return;
            }
            FabricRespawnDiagnostics.watchPackets(player);
            FabricRespawnDiagnostics.line(
                    player,
                    "after_death",
                    "health",
                    player.getHealth(),
                    "deadOrDying",
                    player.isDeadOrDying(),
                    "cause",
                    damageSource.typeHolder().unwrapKey().map(k -> k.identifier().toString()).orElse("?"));
        });

        ServerPlayerEvents.COPY_FROM.register((oldPlayer, newPlayer, alive) -> {
            FabricRespawnDiagnostics.line(
                    newPlayer,
                    "copy_from",
                    "alive",
                    alive,
                    "oldEntityId",
                    oldPlayer.getId(),
                    "newEntityId",
                    newPlayer.getId(),
                    "oldHealth",
                    oldPlayer.getHealth(),
                    "newHealth",
                    newPlayer.getHealth());
        });
    }

    public static void logRefreshOnlineUser(FabricGraniteSkills plugin, ServerPlayer player) {
        if (!FabricRespawnDiagnostics.isEnabled()) {
            return;
        }
        User user = plugin.getUserManager().getUser(player.getUUID());
        ServerPlayer bound = user instanceof FabricUser fu ? FabricUser.getPlayer(fu) : null;
        ServerPlayer live = FabricPlayerEntityRefs.livePlayer(plugin, player.getUUID());
        FabricRespawnDiagnostics.line(
                player,
                "refresh_online_user",
                "boundEntityId",
                bound == null ? "null" : bound.getId(),
                "liveEntityId",
                live == null ? "null" : live.getId(),
                "health",
                player.getHealth());
    }

    public static void logHealDelta(ServerPlayer player, float before, float after, String reason) {
        if (!FabricRespawnDiagnostics.isEnabled()) {
            return;
        }
        if (Math.abs(after - before) < 0.05f && !player.isDeadOrDying()) {
            return;
        }
        FabricRespawnDiagnostics.line(
                player,
                "health_change",
                "reason",
                reason,
                "before",
                before,
                "after",
                after,
                "deadOrDying",
                player.isDeadOrDying());
    }
}
