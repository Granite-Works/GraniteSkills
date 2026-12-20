package dev.granite.graniteskills.fabric;

import dev.granite.graniteskills.api.skill.Skill;
import dev.granite.graniteskills.api.source.SkillSource;
import dev.granite.graniteskills.api.source.type.StatisticXpSource;
import dev.granite.graniteskills.common.config.Option;
import dev.granite.graniteskills.common.scheduler.TaskRunnable;
import dev.granite.graniteskills.common.source.SourceTypes;
import dev.granite.graniteskills.common.user.User;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stat;
import net.minecraft.stats.Stats;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

/**
 * Polls vanilla statistics on a timer (Paper {@code StatisticLeveler}). Supports {@link Stats#CUSTOM} ids
 * (e.g. {@code walk_one_cm}) and typed stats {@code mined/&lt;block&gt;}, {@code used/&lt;item&gt;},
 * {@code broken/&lt;item&gt;}, {@code picked_up/&lt;item&gt;} using registry paths or full ids.
 */
public final class FabricStatisticXpHandler {

    private final FabricGraniteSkills plugin;
    private final Map<UUID, Map<StatisticXpSource, Integer>> tracker = new ConcurrentHashMap<>();

    private FabricStatisticXpHandler(FabricGraniteSkills plugin) {
        this.plugin = plugin;
    }

    public static void start(FabricGraniteSkills plugin) {
        if (!plugin.getSkillManager().isSourceEnabled(SourceTypes.STATISTIC)) {
            return;
        }
        List<SkillSource<StatisticXpSource>> sources = plugin.getSkillManager().getSourcesOfType(StatisticXpSource.class);
        if (sources.isEmpty()) {
            return;
        }
        FabricStatisticXpHandler handler = new FabricStatisticXpHandler(plugin);
        int periodTicks = Math.max(1, plugin.configInt(Option.SOURCE_STATISTIC_GAIN_PERIOD_TICKS));
        TaskRunnable task = new TaskRunnable() {
            @Override
            public void run() {
                handler.tick();
            }
        };
        plugin.getScheduler().timerSync(task, 0, periodTicks * 50L, TimeUnit.MILLISECONDS);
    }

    private void tick() {
        for (ServerPlayer player : plugin.getServer().getPlayerList().getPlayers()) {
            if (player.isSpectator()) {
                continue;
            }
            handlePlayer(player);
        }
    }

    private void handlePlayer(ServerPlayer player) {
        User user = plugin.getUserManager().getUser(player.getUUID());
        for (SkillSource<StatisticXpSource> entry : plugin.getSkillManager().getSourcesOfType(StatisticXpSource.class)) {
            Skill skill = entry.skill();
            if (FabricXpHandlerUtil.shouldBlockXp(plugin, player, skill, SourceTypes.STATISTIC)) {
                continue;
            }
            StatisticXpSource source = entry.source();
            Stat<?> stat = resolveStat(source.getStatistic());
            if (stat == null) {
                continue;
            }
            int current = player.getStats().getValue(stat);
            Map<StatisticXpSource, Integer> playerTracker = tracker.computeIfAbsent(player.getUUID(), u -> new ConcurrentHashMap<>());
            int lastValue = playerTracker.computeIfAbsent(source, s -> current);
            StatisticXpAward.Result result = StatisticXpAward.award(
                    current, lastValue, source.getMinimumIncrease(), source.getMultiplier(), source.getXp());
            if (!result.advanceBaseline() || user == null) {
                continue;
            }
            plugin.getLevelManager().addXp(user, entry.skill(), source, result.xp());
            playerTracker.put(source, current);
        }
    }

    private static Stat<?> resolveStat(String name) {
        if (name == null || name.isEmpty()) {
            return null;
        }
        String raw = name.trim();
        String lower = raw.toLowerCase(Locale.ROOT);
        int slash = lower.indexOf('/');
        if (slash > 0) {
            String kind = lower.substring(0, slash);
            String rest = raw.substring(slash + 1).trim();
            Identifier rid = Identifier.tryParse(rest);
            if (rid == null) {
                rid = Identifier.withDefaultNamespace(rest.toLowerCase(Locale.ROOT));
            }
            return switch (kind) {
                case "mined" -> minedStat(rid);
                case "used" -> usedStat(rid);
                case "broken" -> brokenStat(rid);
                case "picked_up", "pickedup" -> pickedUpStat(rid);
                case "custom" -> customStat(rest.toLowerCase(Locale.ROOT).replace('-', '_'));
                default -> null;
            };
        }
        return customStat(lower);
    }

    private static Stat<?> customStat(String vanillaPath) {
        String path = vanillaPath.toLowerCase(Locale.ROOT);
        Identifier id = switch (path) {
            case "walk_one_cm" -> Stats.WALK_ONE_CM;
            case "sprint_one_cm" -> Stats.SPRINT_ONE_CM;
            case "swim_one_cm" -> Stats.SWIM_ONE_CM;
            case "fly_one_cm" -> Stats.FLY_ONE_CM;
            case "fall_one_cm" -> Stats.FALL_ONE_CM;
            case "climb_one_cm" -> Stats.CLIMB_ONE_CM;
            case "crouch_one_cm" -> Stats.CROUCH_ONE_CM;
            case "aviate_one_cm" -> Stats.AVIATE_ONE_CM;
            default -> Identifier.withDefaultNamespace(path);
        };
        if (!Stats.CUSTOM.contains(id)) {
            return null;
        }
        return Stats.CUSTOM.get(id);
    }

    private static Stat<?> minedStat(Identifier blockId) {
        Block block = BuiltInRegistries.BLOCK.getValue(blockId);
        if (block == null || block == Blocks.AIR) {
            return null;
        }
        return Stats.BLOCK_MINED.get(block);
    }

    private static Stat<?> usedStat(Identifier itemId) {
        Item item = BuiltInRegistries.ITEM.getValue(itemId);
        if (item == null || item == Items.AIR) {
            return null;
        }
        return Stats.ITEM_USED.get(item);
    }

    private static Stat<?> brokenStat(Identifier itemId) {
        Item item = BuiltInRegistries.ITEM.getValue(itemId);
        if (item == null || item == Items.AIR) {
            return null;
        }
        return Stats.ITEM_BROKEN.get(item);
    }

    private static Stat<?> pickedUpStat(Identifier itemId) {
        Item item = BuiltInRegistries.ITEM.getValue(itemId);
        if (item == null || item == Items.AIR) {
            return null;
        }
        return Stats.ITEM_PICKED_UP.get(item);
    }

}
