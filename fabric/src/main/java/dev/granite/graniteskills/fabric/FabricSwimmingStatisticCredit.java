package dev.granite.graniteskills.fabric;

import dev.granite.graniteskills.common.config.Option;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stat;
import net.minecraft.stats.Stats;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Credits {@link Stats#SWIM_ONE_CM} on the server when players sprint-swim so
 * {@link FabricStatisticXpHandler} can award Endurance/Agility {@code swim_per_meter} sources.
 */
public final class FabricSwimmingStatisticCredit {

    private final Map<UUID, Double> lastX = new ConcurrentHashMap<>();
    private final Map<UUID, Double> lastZ = new ConcurrentHashMap<>();
    /** End-of-tick swim stat; used to subtract vanilla movement already credited this tick. */
    private final Map<UUID, Integer> lastSwimStat = new ConcurrentHashMap<>();

    private FabricSwimmingStatisticCredit() {
    }

    public static void register(FabricGraniteSkills plugin) {
        FabricSwimmingStatisticCredit handler = new FabricSwimmingStatisticCredit();
        ServerTickEvents.END_SERVER_TICK.register(server -> handler.onEndTick(plugin, server));
    }

    private void onEndTick(FabricGraniteSkills plugin, MinecraftServer server) {
        if (plugin == null || !plugin.getSkillManager().isSourceEnabled(
                dev.granite.graniteskills.common.source.SourceTypes.STATISTIC)) {
            return;
        }
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            tickPlayer(plugin, player);
        }
    }

    private void tickPlayer(FabricGraniteSkills plugin, ServerPlayer player) {
        UUID id = player.getUUID();
        Stat<?> swimStat = Stats.CUSTOM.get(Stats.SWIM_ONE_CM);
        int statNow = player.getStats().getValue(swimStat);
        int statBaseline = lastSwimStat.getOrDefault(id, statNow);
        int vanillaDelta = Math.max(0, statNow - statBaseline);

        double x = player.getX();
        double z = player.getZ();
        Double prevX = lastX.get(id);
        Double prevZ = lastZ.get(id);
        lastX.put(id, x);
        lastZ.put(id, z);

        if (!FabricSwimAward.countsForSwimOneCm(player)
                || (plugin.configBoolean(Option.DISABLE_IN_CREATIVE_MODE) && player.getAbilities().instabuild)) {
            lastSwimStat.put(id, player.getStats().getValue(swimStat));
            return;
        }
        int cm = FabricSwimAward.horizontalCmSince(
                prevX == null ? Double.NaN : prevX, prevZ == null ? Double.NaN : prevZ, x, z);
        int toCredit = Math.max(0, cm - vanillaDelta);
        if (toCredit > 0) {
            player.awardStat(Stats.SWIM_ONE_CM, toCredit);
        }
        lastSwimStat.put(id, player.getStats().getValue(swimStat));
    }
}
