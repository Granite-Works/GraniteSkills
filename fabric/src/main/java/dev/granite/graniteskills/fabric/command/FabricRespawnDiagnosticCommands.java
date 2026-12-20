package dev.granite.graniteskills.fabric.command;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import dev.granite.graniteskills.fabric.FabricRespawnDiagnostics;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import static net.minecraft.commands.Commands.literal;

public final class FabricRespawnDiagnosticCommands {

    private static final int OP_LEVEL = 2;

    private FabricRespawnDiagnosticCommands() {}

    public static LiteralArgumentBuilder<CommandSourceStack> respawnDiagRoot() {
        return literal("respawndiag")
                .requires(
                        src -> {
                            if (!src.isPlayer()) {
                                return true;
                            }
                            return me.lucko.fabric.api.permissions.v0.Permissions.check(
                                    src, FabricCommandPermissions.RESPAWN_DIAG, OP_LEVEL);
                        })
                .executes(FabricRespawnDiagnosticCommands::status)
                .then(literal("on").executes(ctx -> setEnabled(ctx, true)))
                .then(literal("off").executes(ctx -> setEnabled(ctx, false)))
                .then(literal("status").executes(FabricRespawnDiagnosticCommands::status))
                .then(literal("snapshot")
                        .executes(FabricRespawnDiagnosticCommands::snapshotSelf)
                        .then(
                                Commands.argument("player", StringArgumentType.word())
                                        .suggests(FabricCommandSuggestionProviders.onlinePlayers())
                                        .executes(FabricRespawnDiagnosticCommands::snapshotOther)));
    }

    private static int setEnabled(CommandContext<CommandSourceStack> ctx, boolean enabled) {
        return FabricCommandPluginState.runtimeReadyOrEmpty()
                .map(p -> {
                    FabricRespawnDiagnostics.setRuntimeEnabled(enabled);
                    if (enabled && p.getServer() != null) {
                        FabricRespawnDiagnostics.bindServer(p.getServer());
                    }
                    String path = p.getServer() == null
                            ? "logs/graniteskills-respawn-diag.log"
                            : p.getServer()
                                    .getServerDirectory()
                                    .resolve("logs/graniteskills-respawn-diag.log")
                                    .toAbsolutePath()
                                    .toString();
                    ctx.getSource()
                            .sendSuccess(
                                    () -> Component.literal(
                                            "GraniteSkills respawn diagnostics: "
                                                    + (enabled ? "ON" : "OFF")
                                                    + " — log: "
                                                    + path),
                                    true);
                    return 1;
                })
                .orElseGet(() -> {
                    ctx.getSource().sendFailure(Component.literal("GraniteSkills is still starting."));
                    return 0;
                });
    }

    private static int status(CommandContext<CommandSourceStack> ctx) {
        boolean on = FabricRespawnDiagnostics.isEnabled();
        String fileHint = "logs/graniteskills-respawn-diag.log (under server directory)";
        ctx.getSource()
                .sendSuccess(
                        () -> Component.literal("GraniteSkills respawn diagnostics: " + (on ? "ON" : "OFF") + " — " + fileHint),
                        false);
        return 1;
    }

    private static int snapshotSelf(CommandContext<CommandSourceStack> ctx) {
        ServerPlayer self = ctx.getSource().getPlayer();
        if (self == null) {
            ctx.getSource().sendFailure(Component.literal("Run as a player or specify a target player."));
            return 0;
        }
        return writeSnapshot(ctx, self);
    }

    private static int snapshotOther(CommandContext<CommandSourceStack> ctx) {
        String name = StringArgumentType.getString(ctx, "player");
        ServerPlayer target =
                FabricCommandPlayerTarget.findOnline(ctx.getSource().getServer(), name).orElse(null);
        if (target == null) {
            ctx.getSource().sendFailure(Component.literal("Player not found: " + name));
            return 0;
        }
        return writeSnapshot(ctx, target);
    }

    private static int writeSnapshot(CommandContext<CommandSourceStack> ctx, ServerPlayer target) {
        return FabricCommandPluginState.pluginOrEmpty()
                .map(p -> {
                    if (!FabricRespawnDiagnostics.isEnabled()) {
                        ctx.getSource()
                                .sendFailure(
                                        Component.literal(
                                                "Enable first: JVM -Dgraniteskills.respawn.diag=true and/or /respawndiag on"));
                        return 0;
                    }
                    FabricRespawnDiagnostics.writeSnapshotFile(p, target);
                    ctx.getSource()
                            .sendSuccess(
                                    () -> Component.literal(
                                            "Wrote respawn snapshot for "
                                                    + target.getName().getString()
                                                    + " — see logs/graniteskills-respawn-snapshot-"
                                                    + target.getName().getString()
                                                    + ".txt"),
                                    true);
                    return 1;
                })
                .orElse(0);
    }
}
