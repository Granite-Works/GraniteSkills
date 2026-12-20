package dev.granite.graniteskills.fabric.command;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import dev.granite.graniteskills.fabric.FabricPlayerSessionDiagnostics;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.nio.file.Path;

import static net.minecraft.commands.Commands.literal;

/**
 * Opt-in session snapshot for an affected player (bound vs live, sidebar, mana readiness).
 * Does not reset profiles or force scoreboard takeover.
 */
public final class FabricPlayerSessionDiagCommands {

    private static final int OP_LEVEL = 2;

    private FabricPlayerSessionDiagCommands() {}

    public static LiteralArgumentBuilder<CommandSourceStack> gsDiagRoot() {
        return literal("gsdiag")
                .requires(
                        src -> {
                            if (!src.isPlayer()) {
                                return true;
                            }
                            return me.lucko.fabric.api.permissions.v0.Permissions.check(
                                    src, FabricCommandPermissions.SESSION_DIAG, OP_LEVEL);
                        })
                .then(literal("snapshot")
                        .executes(FabricPlayerSessionDiagCommands::snapshotSelf)
                        .then(
                                Commands.argument("player", StringArgumentType.word())
                                        .suggests(FabricCommandSuggestionProviders.onlinePlayers())
                                        .executes(FabricPlayerSessionDiagCommands::snapshotOther)))
                .executes(ctx -> {
                    ctx.getSource()
                            .sendSuccess(
                                    () -> Component.literal(
                                            "Usage: /gsdiag snapshot [player] — writes logs/graniteskills-session-diag-<name>.txt and INFO [SessionDiag]"),
                                    false);
                    return 1;
                });
    }

    private static int snapshotSelf(CommandContext<CommandSourceStack> ctx) {
        ServerPlayer self = ctx.getSource().getPlayer();
        if (self == null) {
            ctx.getSource().sendFailure(Component.literal("Run as a player or specify a target."));
            return 0;
        }
        return write(ctx, self);
    }

    private static int snapshotOther(CommandContext<CommandSourceStack> ctx) {
        String name = StringArgumentType.getString(ctx, "player");
        ServerPlayer target =
                FabricCommandPlayerTarget.findOnline(ctx.getSource().getServer(), name).orElse(null);
        if (target == null) {
            ctx.getSource().sendFailure(Component.literal("Player not found: " + name));
            return 0;
        }
        return write(ctx, target);
    }

    private static int write(CommandContext<CommandSourceStack> ctx, ServerPlayer target) {
        return FabricCommandPluginState.pluginOrEmpty()
                .map(p -> {
                    try {
                        Path file = FabricPlayerSessionDiagnostics.writeReport(p, target);
                        ctx.getSource()
                                .sendSuccess(
                                        () -> Component.literal(
                                                "Session diag for "
                                                        + target.getName().getString()
                                                        + " → "
                                                        + file.toAbsolutePath()
                                                        + " (also [SessionDiag] in latest.log)"),
                                        true);
                        return 1;
                    } catch (Exception e) {
                        ctx.getSource().sendFailure(Component.literal("Diag failed: " + e));
                        return 0;
                    }
                })
                .orElseGet(() -> {
                    ctx.getSource().sendFailure(Component.literal("GraniteSkills is still starting."));
                    return 0;
                });
    }
}
