package dev.granite.graniteskills.fabric.mixin;

import dev.granite.graniteskills.fabric.FabricRespawnDiagnostics;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerList.class)
public abstract class PlayerListRespawnDiagMixin {

    @Inject(method = "respawn", at = @At("HEAD"))
    private void graniteskills$diagPlayerListRespawnEnter(
            ServerPlayer player,
            boolean bl,
            Entity.RemovalReason removalReason,
            CallbackInfoReturnable<ServerPlayer> cir) {
        if (!FabricRespawnDiagnostics.isEnabled()) {
            return;
        }
        FabricRespawnDiagnostics.line(
                player,
                "player_list_respawn_enter",
                "keepInventory",
                bl,
                "health",
                player.getHealth(),
                "deadOrDying",
                player.isDeadOrDying(),
                "removalReason",
                removalReason);
    }

    @Inject(method = "respawn", at = @At("RETURN"))
    private void graniteskills$diagPlayerListRespawnReturn(
            ServerPlayer player,
            boolean bl,
            Entity.RemovalReason removalReason,
            CallbackInfoReturnable<ServerPlayer> cir) {
        if (!FabricRespawnDiagnostics.isEnabled()) {
            return;
        }
        ServerPlayer result = cir.getReturnValue();
        FabricRespawnDiagnostics.line(
                result != null ? result : player,
                "player_list_respawn_exit",
                "resultEntityId",
                result == null ? "null" : result.getId(),
                "sameRef",
                result == player,
                "health",
                result == null ? -1 : result.getHealth(),
                "deadOrDying",
                result != null && result.isDeadOrDying());
    }
}
