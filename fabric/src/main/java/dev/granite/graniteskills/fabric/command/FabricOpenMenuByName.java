package dev.granite.graniteskills.fabric.command;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import dev.granite.graniteskills.api.skill.Skill;
import dev.granite.graniteskills.api.stat.Stat;
import dev.granite.graniteskills.fabric.FabricGraniteSkills;
import dev.granite.graniteskills.fabric.menu.FabricGraniteSkillsMenus;
import dev.granite.graniteskills.fabric.menu.FabricLeaderboardMenuGui;
import dev.granite.graniteskills.fabric.menu.FabricMenuKeys;
import dev.granite.graniteskills.fabric.menu.FabricMenuUserReadiness;
import dev.granite.graniteskills.fabric.text.FabricGraniteText;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;

import java.util.Comparator;
import java.util.Locale;

/**
 * Paper-style {@code /skills openmenu <menuName> …} entry: first token is a menu id (built-in
 * whitelist), then optional target / skill / stat / sort tokens. Literal subnodes on
 * {@link FabricOpenMenuCommands} remain for tab completion; this path catches ids by name.
 */
public final class FabricOpenMenuByName {

    private static final String ARG_MENU = "menu_name";
    private static final String ARG_A = "open_arg_a";
    private static final String ARG_B = "open_arg_b";
    private static final String ARG_C = "open_arg_c";

    private FabricOpenMenuByName() {}

    public static ArgumentBuilder<CommandSourceStack, ?> argumentBranch() {
        return Commands.argument(ARG_MENU, StringArgumentType.word())
                .suggests(FabricCommandSuggestionProviders.builtInOpenMenuIds())
                .executes(ctx -> dispatch(ctx, 0))
                .then(
                        Commands.argument(ARG_A, StringArgumentType.word())
                                .executes(ctx -> dispatch(ctx, 1))
                                .then(
                                        Commands.argument(ARG_B, StringArgumentType.word())
                                                .executes(ctx -> dispatch(ctx, 2))
                                                .then(
                                                        Commands.argument(
                                                                        ARG_C, StringArgumentType.word())
                                                                .executes(ctx -> dispatch(ctx, 3)))));
    }

    private static int dispatch(CommandContext<CommandSourceStack> ctx, int argCount) {
        return FabricCommandPluginState.runtimeReadyOrEmpty()
                .map(p -> dispatchLoaded(ctx, p, argCount))
                .orElse(0);
    }

    private static int dispatchLoaded(
            CommandContext<CommandSourceStack> ctx, FabricGraniteSkills p, int argCount) {
        String rawMenu = StringArgumentType.getString(ctx, ARG_MENU);
        String menu = FabricCommandBuiltInMenuId.resolveForOpenCommand(rawMenu).orElse(null);
        if (menu == null) {
            ctx.getSource()
                    .sendFailure(
                            FabricGraniteText.key(
                                    "graniteskills.granite.command.openmenu.unknown_built_in"));
            return 0;
        }
        String a = argCount >= 1 ? StringArgumentType.getString(ctx, ARG_A) : null;
        String b = argCount >= 2 ? StringArgumentType.getString(ctx, ARG_B) : null;
        String c = argCount >= 3 ? StringArgumentType.getString(ctx, ARG_C) : null;
        return switch (menu) {
            case FabricMenuKeys.SKILLS, FabricMenuKeys.STATS, FabricMenuKeys.UNCLAIMED_ITEMS ->
                    openListMenu(ctx, p, menu, a);
            case FabricMenuKeys.LEVEL_PROGRESSION -> openSkillContextMenu(ctx, p, a, b);
            case FabricMenuKeys.SOURCES -> openSourcesNamed(ctx, p, a, b, c);
            case FabricMenuKeys.STAT_INFO -> openStatContextMenu(ctx, p, a, b);
            case FabricMenuKeys.ABILITIES -> openAbilitiesNamed(ctx, p, a, b);
            case FabricMenuKeys.LEADERBOARD -> openLeaderboardNamed(ctx, p, a, b);
            default -> {
                ctx.getSource()
                        .sendFailure(
                                FabricGraniteText.key(
                                        "graniteskills.granite.command.openmenu.unknown_built_in"));
                yield 0;
            }
        };
    }

    private static int openListMenu(
            CommandContext<CommandSourceStack> ctx,
            FabricGraniteSkills p,
            String menuId,
            String maybeTarget) {
        CommandSourceStack s = ctx.getSource();
        ServerPlayer viewer =
                maybeTarget == null ? asPlayer(s) : resolveTarget(s, maybeTarget);
        if (viewer == null) {
            s.sendFailure(
                    FabricGraniteText.key("graniteskills.granite.command.openmenu.console_specify"));
            return 0;
        }
        if (maybeTarget != null && FabricOpenMenuCommands.lacksOpenOthersPublic(s, viewer)) {
            return 0;
        }
        if (FabricMenuUserReadiness.loadedUserOrWarn(p, viewer) == null) {
            return 1;
        }
        FabricGraniteSkillsMenus.open(menuId, viewer, p);
        return 1;
    }

    private static int openSkillContextMenu(
            CommandContext<CommandSourceStack> ctx, FabricGraniteSkills p, String a, String b) {
        CommandSourceStack s = ctx.getSource();
        if (a == null) {
            s.sendFailure(
                    FabricGraniteText.key(
                            "graniteskills.granite.command.openmenu.context.console_specify"));
            return 0;
        }
        ServerPlayer target;
        String skillRaw;
        if (b != null) {
            target = resolveTarget(s, a);
            skillRaw = b;
            if (target == null) {
                return 0;
            }
            if (FabricOpenMenuCommands.lacksOpenOthersPublic(s, target)) {
                return 0;
            }
        } else {
            target = asPlayer(s);
            skillRaw = a;
            if (target == null) {
                s.sendFailure(
                        FabricGraniteText.key(
                                "graniteskills.granite.command.openmenu.context.console_specify"));
                return 0;
            }
        }
        Skill skill = FabricCommandSkillParser.parse(p, skillRaw);
        if (skill == null) {
            s.sendFailure(
                    FabricGraniteText.key(
                            "graniteskills.granite.command.openmenu.unknown_skill", skillRaw));
            return 0;
        }
        FabricGraniteSkillsMenus.openLevelProgression(skill, target, p);
        return 1;
    }

    private static int openStatContextMenu(
            CommandContext<CommandSourceStack> ctx, FabricGraniteSkills p, String a, String b) {
        CommandSourceStack s = ctx.getSource();
        if (a == null) {
            s.sendFailure(
                    FabricGraniteText.key(
                            "graniteskills.granite.command.openmenu.context.console_specify"));
            return 0;
        }
        ServerPlayer target;
        String statRaw;
        if (b != null) {
            target = resolveTarget(s, a);
            statRaw = b;
            if (target == null) {
                return 0;
            }
            if (FabricOpenMenuCommands.lacksOpenOthersPublic(s, target)) {
                return 0;
            }
        } else {
            target = asPlayer(s);
            statRaw = a;
            if (target == null) {
                s.sendFailure(
                        FabricGraniteText.key(
                                "graniteskills.granite.command.openmenu.context.console_specify"));
                return 0;
            }
        }
        Stat stat = FabricCommandStatParser.parse(p, statRaw);
        if (stat == null) {
            s.sendFailure(
                    FabricGraniteText.key(
                            "graniteskills.granite.command.openmenu.unknown_stat", statRaw));
            return 0;
        }
        FabricGraniteSkillsMenus.openStatInfo(stat, target, p);
        return 1;
    }

    private static int openSourcesNamed(
            CommandContext<CommandSourceStack> ctx,
            FabricGraniteSkills p,
            String a,
            String b,
            String c) {
        if (a == null) {
            ctx.getSource()
                    .sendFailure(
                            FabricGraniteText.key(
                                    "graniteskills.granite.command.openmenu.context.console_specify"));
            return 0;
        }
        CommandSourceStack s = ctx.getSource();
        ServerPlayer menuPlayer;
        String skillRaw;
        String sortRaw = null;

        if (c != null) {
            menuPlayer = resolveTarget(s, a);
            if (menuPlayer == null) {
                return 0;
            }
            skillRaw = b;
            sortRaw = c;
        } else if (b != null
                && FabricCommandPlayerTarget.findOnline(s.getServer(), a).isPresent()
                && FabricCommandSkillParser.parse(p, b) != null) {
            menuPlayer = resolveTarget(s, a);
            if (menuPlayer == null) {
                return 0;
            }
            skillRaw = b;
        } else if (b != null) {
            menuPlayer = asPlayer(s);
            skillRaw = a;
            sortRaw = b;
        } else {
            menuPlayer = asPlayer(s);
            skillRaw = a;
        }
        if (menuPlayer == null) {
            s.sendFailure(
                    FabricGraniteText.key(
                            "graniteskills.granite.command.openmenu.context.console_specify"));
            return 0;
        }
        ServerPlayer self = asPlayer(s);
        boolean selfPath =
                self != null && menuPlayer.getUUID().equals(self.getUUID());
        if (!selfPath && FabricOpenMenuCommands.lacksOpenOthersPublic(s, menuPlayer)) {
            return 0;
        }
        FabricSourceSortType sort =
                FabricSourceSortType.fromTokenStrict(sortRaw).orElse(FabricSourceSortType.ASCENDING);
        return FabricOpenMenuCommands.openSourcesFromOpenMenu(
                p, s, menuPlayer, skillRaw, sort, 0, selfPath, true);
    }

    private static int openAbilitiesNamed(
            CommandContext<CommandSourceStack> ctx, FabricGraniteSkills p, String a, String b) {
        CommandSourceStack s = ctx.getSource();
        if (a == null) {
            ServerPlayer self = asPlayer(s);
            if (self == null) {
                s.sendFailure(
                        FabricGraniteText.key(
                                "graniteskills.granite.command.openmenu.abilities_console"));
                return 0;
            }
            Skill def = firstEnabledSkill(p);
            if (def == null) {
                s.sendFailure(
                        FabricGraniteText.key(
                                "graniteskills.granite.command.openmenu.abilities_no_enabled_skill"));
                return 0;
            }
            FabricGraniteSkillsMenus.openAbilities(def, self, p, 0);
            return 1;
        }
        Skill asSkill = FabricCommandSkillParser.parse(p, a);
        if (asSkill != null) {
            ServerPlayer self = asPlayer(s);
            if (self == null) {
                s.sendFailure(
                        FabricGraniteText.key(
                                "graniteskills.granite.command.openmenu.abilities_console"));
                return 0;
            }
            FabricGraniteSkillsMenus.openAbilities(asSkill, self, p, 0);
            return 1;
        }
        if (b == null) {
            s.sendFailure(
                    FabricGraniteText.key(
                            "graniteskills.granite.command.openmenu.abilities_bad_token", a));
            return 0;
        }
        ServerPlayer target = resolveTarget(s, a);
        if (target == null) {
            return 0;
        }
        if (FabricOpenMenuCommands.lacksOpenOthersPublic(s, target)) {
            return 0;
        }
        Skill skill = FabricCommandSkillParser.parse(p, b);
        if (skill == null) {
            s.sendFailure(
                    FabricGraniteText.key(
                            "graniteskills.granite.command.openmenu.unknown_skill", b));
            return 0;
        }
        FabricGraniteSkillsMenus.openAbilities(skill, target, p, 0);
        return 1;
    }

    private static int openLeaderboardNamed(
            CommandContext<CommandSourceStack> ctx,
            FabricGraniteSkills p,
            String a,
            String b) {
        CommandSourceStack s = ctx.getSource();
        ServerPlayer self = asPlayer(s);
        if (a == null) {
            if (self == null) {
                s.sendFailure(
                        FabricGraniteText.key(
                                "graniteskills.granite.command.openmenu.leaderboard_console"));
                return 0;
            }
            FabricLeaderboardMenuGui.open(
                    self, p, FabricLeaderboardMenuGui.Mode.POWER, null, 1);
            return 1;
        }
        if ("average".equalsIgnoreCase(a)) {
            if (self == null) {
                s.sendFailure(
                        FabricGraniteText.key(
                                "graniteskills.granite.command.openmenu.leaderboard_console"));
                return 0;
            }
            FabricLeaderboardMenuGui.open(
                    self, p, FabricLeaderboardMenuGui.Mode.AVERAGE, null, parsePageToken(b));
            return 1;
        }
        Integer asPage = tryPage(a);
        if (asPage != null && self != null) {
            FabricLeaderboardMenuGui.open(
                    self, p, FabricLeaderboardMenuGui.Mode.POWER, null, asPage);
            return 1;
        }
        ServerPlayer target = resolveTarget(s, a);
        if (target != null) {
            if (FabricOpenMenuCommands.lacksOpenOthersPublic(s, target)) {
                return 0;
            }
            if (b != null && "average".equalsIgnoreCase(b)) {
                FabricLeaderboardMenuGui.open(
                        target, p, FabricLeaderboardMenuGui.Mode.AVERAGE, null, 1);
                return 1;
            }
            Skill skill = FabricCommandSkillParser.parse(p, b);
            if (skill != null) {
                FabricLeaderboardMenuGui.open(
                        target, p, FabricLeaderboardMenuGui.Mode.SKILL, skill, 1);
                return 1;
            }
            FabricLeaderboardMenuGui.open(
                    target, p, FabricLeaderboardMenuGui.Mode.POWER, null, parsePageToken(b));
            return 1;
        }
        Skill skill = FabricCommandSkillParser.parse(p, a);
        if (skill != null && self != null) {
            FabricLeaderboardMenuGui.open(
                    self, p, FabricLeaderboardMenuGui.Mode.SKILL, skill, parsePageToken(b));
            return 1;
        }
        s.sendFailure(
                FabricGraniteText.key(
                        "graniteskills.granite.command.openmenu.leaderboard_bad_token", a));
        return 0;
    }

    private static Skill firstEnabledSkill(FabricGraniteSkills p) {
        return p.getSkillManager().getEnabledSkills().stream()
                .min(Comparator.comparing(s -> s.getId().getKey().toLowerCase(Locale.ROOT)))
                .orElse(null);
    }

    private static int parsePageToken(String raw) {
        Integer p = tryPage(raw);
        return p == null ? 1 : p;
    }

    private static Integer tryPage(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            int v = Integer.parseInt(raw);
            return Math.max(1, v);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static ServerPlayer asPlayer(CommandSourceStack s) {
        return s.getEntity() instanceof ServerPlayer sp ? sp : null;
    }

    private static ServerPlayer resolveTarget(CommandSourceStack s, String name) {
        var found = FabricCommandPlayerTarget.findOnline(s.getServer(), name);
        if (found.isEmpty()) {
            s.sendFailure(
                    FabricGraniteText.key("graniteskills.granite.command.xp.player_not_found", name));
            return null;
        }
        return found.get();
    }
}
