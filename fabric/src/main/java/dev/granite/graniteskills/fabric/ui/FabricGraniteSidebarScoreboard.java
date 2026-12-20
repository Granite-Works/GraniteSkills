package dev.granite.graniteskills.fabric.ui;

import dev.granite.graniteskills.common.user.User;
import dev.granite.graniteskills.fabric.FabricUser;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.numbers.BlankFormat;
import net.minecraft.network.protocol.game.ClientboundResetScorePacket;
import net.minecraft.network.protocol.game.ClientboundSetDisplayObjectivePacket;
import net.minecraft.network.protocol.game.ClientboundSetObjectivePacket;
import net.minecraft.network.protocol.game.ClientboundSetScorePacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.world.scores.criteria.ObjectiveCriteria;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Per-player scoreboard sidebar via connection-scoped packets. Uses objectives named {@code gs<14hex>}
 * (16-char vanilla limit) so entries rarely collide between players.
 */
public final class FabricGraniteSidebarScoreboard {

    private static final int MAX_EXTRA_LINES = 10;
    private static final BlankFormat HIDDEN_SCORE = BlankFormat.INSTANCE;

    private final Map<UUID, String> objectiveByPlayer = new ConcurrentHashMap<>();
    private final Map<UUID, Set<String>> entriesByPlayer = new ConcurrentHashMap<>();
    private final Map<UUID, Object> playerLocks = new ConcurrentHashMap<>();

    public void show(
            User user, Component title, Component hpLine, Component manaLine, List<Component> extraLines) {
        ServerPlayer player = FabricUser.getPlayer(user);
        if (player == null) {
            return;
        }
        synchronized (lock(player.getUUID())) {
            UUID uuid = player.getUUID();
            String objectiveName = objectiveName(uuid);
            Scoreboard scoreboard = player.level().getServer().getScoreboard();
            Objective objective = scoreboard.getObjective(objectiveName);
            if (objective == null) {
                objective =
                        scoreboard.addObjective(
                                objectiveName,
                                ObjectiveCriteria.DUMMY,
                                title,
                                ObjectiveCriteria.RenderType.INTEGER,
                                false,
                                null);
                final Objective added = objective;
                FabricSidebarPacketContext.runGraniteOwned(
                        () ->
                                player.connection.send(
                                        new ClientboundSetObjectivePacket(
                                                added, ClientboundSetObjectivePacket.METHOD_ADD)));
            } else {
                objective.setDisplayName(title);
                final Objective existing = objective;
                FabricSidebarPacketContext.runGraniteOwned(
                        () ->
                                player.connection.send(
                                        new ClientboundSetObjectivePacket(
                                                existing, ClientboundSetObjectivePacket.METHOD_CHANGE)));
            }
            objectiveByPlayer.put(uuid, objectiveName);

            if (FabricSidebarDisplayTracker.mayBindGraniteDisplay(player)) {
                final Objective displayObjective = objective;
                FabricSidebarPacketContext.runGraniteOwned(
                        () ->
                                player.connection.send(
                                        new ClientboundSetDisplayObjectivePacket(
                                                DisplaySlot.SIDEBAR, displayObjective)));
            } else {
                FabricSidebarConnectionDiagnostics.logIfSidebarRefreshBlocked(user, "sidebar_show");
            }

            List<Line> lines = new ArrayList<>();
            lines.add(new Line('h', 4, hpLine));
            lines.add(new Line('m', 3, manaLine));
            int limit = Math.min(extraLines.size(), MAX_EXTRA_LINES);
            int score = 2;
            for (int i = 0; i < limit; i++) {
                lines.add(new Line(slotChar(i), score--, extraLines.get(i)));
            }

            Set<String> nextEntries = new HashSet<>();
            for (Line line : lines) {
                String entry = entryName(uuid, line.slot());
                nextEntries.add(entry);
                sendLine(player, objectiveName, entry, line.score(), line.text());
            }
            Set<String> previous = entriesByPlayer.getOrDefault(uuid, Set.of());
            for (String stale : previous) {
                if (!nextEntries.contains(stale)) {
                    FabricSidebarPacketContext.runGraniteOwned(
                            () ->
                                    player.connection.send(
                                            new ClientboundResetScorePacket(stale, objectiveName)));
                }
            }
            entriesByPlayer.put(uuid, nextEntries);
        }
    }

    private static char slotChar(int index) {
        if (index == 0) {
            return 's';
        }
        return (char) ('a' + index - 1);
    }

    private record Line(char slot, int score, Component text) {}

    private static void sendLine(
            ServerPlayer player, String objectiveName, String owner, int score, Component display) {
        FabricSidebarPacketContext.runGraniteOwned(
                () ->
                        player.connection.send(
                                new ClientboundSetScorePacket(
                                        owner,
                                        objectiveName,
                                        score,
                                        Optional.of(display),
                                        Optional.of(HIDDEN_SCORE))));
    }

    /**
     * Hides Granite sidebar content. Clears the client SIDEBAR slot only when Granite still owns it (foreign HUDs
     * remain).
     */
    public void hide(User user) {
        ServerPlayer player = FabricUser.getPlayer(user);
        if (player == null) {
            objectiveByPlayer.remove(user.getUuid());
            entriesByPlayer.remove(user.getUuid());
            FabricSidebarDisplayTracker.dropUuid(user.getUuid());
            return;
        }
        clearPlayer(player, false);
    }

    public void clearAll(ServerPlayer[] online) {
        for (ServerPlayer player : online) {
            clearPlayer(player, false);
        }
        objectiveByPlayer.clear();
        entriesByPlayer.clear();
    }

    /** Disconnect / full teardown: drop Granite lines; clear display only when Granite owns the client slot. */
    public void dropPlayer(ServerPlayer player) {
        clearPlayer(player, true);
        FabricSidebarDisplayTracker.drop(player);
    }

    private void clearPlayer(ServerPlayer player, boolean removeServerObjective) {
        UUID uuid = player.getUUID();
        synchronized (lock(uuid)) {
            String objectiveName = objectiveByPlayer.remove(uuid);
            boolean graniteOwned =
                    FabricSidebarDisplayTracker.owner(player) == FabricSidebarDisplayTracker.Owner.GRANITE;
            Set<String> entries = entriesByPlayer.remove(uuid);
            if (objectiveName == null) {
                if (graniteOwned) {
                    FabricSidebarPacketContext.runGraniteOwned(
                            () ->
                                    player.connection.send(
                                            new ClientboundSetDisplayObjectivePacket(DisplaySlot.SIDEBAR, null)));
                }
                return;
            }
            if (entries != null) {
                for (String entry : entries) {
                    FabricSidebarPacketContext.runGraniteOwned(
                            () ->
                                    player.connection.send(
                                            new ClientboundResetScorePacket(entry, objectiveName)));
                }
            }
            if (graniteOwned) {
                FabricSidebarPacketContext.runGraniteOwned(
                        () ->
                                player.connection.send(
                                        new ClientboundSetDisplayObjectivePacket(DisplaySlot.SIDEBAR, null)));
            }
            if (!removeServerObjective) {
                return;
            }
            Scoreboard scoreboard = player.level().getServer().getScoreboard();
            Objective objective = scoreboard.getObjective(objectiveName);
            if (objective != null) {
                FabricSidebarPacketContext.runGraniteOwned(
                        () ->
                                player.connection.send(
                                        new ClientboundSetObjectivePacket(
                                                objective, ClientboundSetObjectivePacket.METHOD_REMOVE)));
                scoreboard.removeObjective(objective);
            }
        }
    }

    private Object lock(UUID uuid) {
        return playerLocks.computeIfAbsent(uuid, id -> new Object());
    }

    public static boolean isGraniteObjectiveName(String name) {
        return name != null && name.startsWith("gs") && name.length() == 16;
    }

    public static String objectiveName(UUID uuid) {
        String hex = uuid.toString().replace("-", "");
        return "gs" + hex.substring(0, 14);
    }

    public static String entryName(UUID uuid, char slot) {
        return "g" + hexCompact(uuid) + slot;
    }

    private static String hexCompact(UUID uuid) {
        return uuid.toString().replace("-", "").substring(0, 6);
    }

    public Set<String> ownedObjectives() {
        return Set.copyOf(objectiveByPlayer.values());
    }
}
