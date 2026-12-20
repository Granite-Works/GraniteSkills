package dev.granite.graniteskills.fabric;

import dev.granite.graniteskills.common.user.User;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.Attributes;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Bounded death/respawn tracing (no per-tick spam). Enable at JVM start and/or toggle in-game.
 *
 * <p>JVM: {@code -Dgraniteskills.respawn.diag=true}
 * <p>Env: {@code GRANITESKILLS_RESPAWN_DIAG=1} or {@code true}
 * <p>In-game: {@code /respawndiag on|off|status|snapshot [player]}
 * <p>Output file (when JVM flag or env enables file logging): {@code logs/graniteskills-respawn-diag.log}
 * under the server directory. Disable file only: {@code -Dgraniteskills.respawn.diag.file=false}
 */
public final class FabricRespawnDiagnostics {

    private static final Logger LOG = LogManager.getLogger("GraniteSkills/RespawnDiag");
    private static final int MAX_EVENTS_PER_PLAYER = 120;
    private static final int PACKET_WINDOW_SEC = 90;
    private static final AtomicBoolean RUNTIME_ENABLED = new AtomicBoolean(false);
    private static final boolean JVM_ENABLED =
            Boolean.getBoolean("graniteskills.respawn.diag")
                    || "1".equals(System.getenv("GRANITESKILLS_RESPAWN_DIAG"))
                    || "true".equalsIgnoreCase(System.getenv("GRANITESKILLS_RESPAWN_DIAG"));

    private static final Map<UUID, Deque<String>> RECENT = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> PACKET_WATCH_UNTIL_TICK = new ConcurrentHashMap<>();
    private static volatile @Nullable Path logFile;
    private static volatile long serverTick;

    private FabricRespawnDiagnostics() {}

    public static void setRuntimeEnabled(boolean enabled) {
        RUNTIME_ENABLED.set(enabled);
        if (enabled) {
            line(null, "diag_runtime_enabled");
        } else {
            line(null, "diag_runtime_disabled");
        }
    }

    public static boolean isEnabled() {
        return JVM_ENABLED || RUNTIME_ENABLED.get();
    }

    public static boolean isFileLogging() {
        return isEnabled()
                && !"false".equalsIgnoreCase(System.getProperty("graniteskills.respawn.diag.file", "true"));
    }

    public static void bindServer(MinecraftServer server) {
        if (!isEnabled()) {
            return;
        }
        logFile = server.getServerDirectory().resolve("logs").resolve("graniteskills-respawn-diag.log");
        try {
            Files.createDirectories(logFile.getParent());
            if (!Files.exists(logFile)) {
                Files.writeString(
                        logFile,
                        "# GraniteSkills respawn diagnostics. Disable: remove JVM flag and /respawndiag off\n",
                        StandardCharsets.UTF_8);
            }
        } catch (IOException e) {
            LOG.warn("Could not prepare respawn diag log file", e);
        }
    }

    public static void onServerTick(MinecraftServer server) {
        serverTick = server.getTickCount();
    }

    public static void watchPackets(@Nullable ServerPlayer player) {
        if (!isEnabled() || player == null) {
            return;
        }
        long until = serverTick + PACKET_WINDOW_SEC * 20L;
        PACKET_WATCH_UNTIL_TICK.put(player.getUUID(), until);
    }

    public static boolean shouldLogPacket(UUID playerId) {
        if (!isEnabled()) {
            return false;
        }
        Long until = PACKET_WATCH_UNTIL_TICK.get(playerId);
        return until != null && serverTick <= until;
    }

    public static void line(@Nullable ServerPlayer context, String event, Object... kv) {
        if (!isEnabled()) {
            return;
        }
        StringBuilder sb = new StringBuilder(160);
        sb.append("tick=").append(serverTick);
        sb.append(" ts=").append(Instant.now());
        if (context != null) {
            sb.append(" player=").append(context.getName().getString());
            sb.append(" uuid=").append(context.getUUID());
            sb.append(" entityId=").append(context.getId());
        }
        sb.append(" event=").append(event);
        for (int i = 0; i + 1 < kv.length; i += 2) {
            sb.append(' ').append(kv[i]).append('=').append(kv[i + 1]);
        }
        String line = sb.toString();
        LOG.info(line);
        if (context != null) {
            RECENT.computeIfAbsent(context.getUUID(), u -> new ArrayDeque<>()).addLast(line);
            trimRecent(context.getUUID());
        }
        appendFile(line);
    }

    private static void trimRecent(UUID id) {
        Deque<String> q = RECENT.get(id);
        if (q == null) {
            return;
        }
        while (q.size() > MAX_EVENTS_PER_PLAYER) {
            q.removeFirst();
        }
    }

    private static void appendFile(String line) {
        if (!isFileLogging()) {
            return;
        }
        Path file = logFile;
        if (file == null) {
            return;
        }
        try {
            Files.writeString(file, line + "\n", StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException e) {
            LOG.warn("respawn diag file write failed", e);
        }
    }

    public static void logReplacement(ServerPlayer oldPlayer, ServerPlayer newPlayer) {
        if (!isEnabled()) {
            return;
        }
        String name = newPlayer == null ? "?" : newPlayer.getName().getString();
        int oldId = oldPlayer == null ? -1 : oldPlayer.getId();
        int newId = newPlayer == null ? -1 : newPlayer.getId();
        float health = newPlayer == null ? -1f : newPlayer.getHealth();
        boolean dead = newPlayer != null && newPlayer.isDeadOrDying();
        line(
                newPlayer,
                "respawn_rebind",
                "oldEntityId",
                oldId,
                "newEntityId",
                newId,
                "health",
                health,
                "deadOrDying",
                dead);
        watchPackets(newPlayer);
    }

    public static String snapshot(FabricGraniteSkills plugin, ServerPlayer subject) {
        if (!isEnabled()) {
            return "Respawn diagnostics are OFF. Enable with -Dgraniteskills.respawn.diag=true and/or /respawndiag on";
        }
        StringBuilder out = new StringBuilder(2048);
        out.append("=== GraniteSkills respawn snapshot ===\n");
        out.append("tick=").append(serverTick).append(" ts=").append(Instant.now()).append('\n');
        appendPlayerState(plugin, subject, out);
        out.append("\n--- recent events ---\n");
        Deque<String> events = RECENT.get(subject.getUUID());
        if (events == null || events.isEmpty()) {
            out.append("(none recorded for this uuid)\n");
        } else {
            for (String e : events) {
                out.append(e).append('\n');
            }
        }
        String text = out.toString();
        appendFile(text.replace("\n", " | "));
        LOG.info("respawn_snapshot written for {}", subject.getName().getString());
        return text;
    }

    public static void writeSnapshotFile(FabricGraniteSkills plugin, ServerPlayer subject) {
        String text = snapshot(plugin, subject);
        Path file = logFile;
        if (file == null && plugin.getServer() != null) {
            bindServer(plugin.getServer());
            file = logFile;
        }
        if (file != null) {
            Path snap = file.getParent().resolve("graniteskills-respawn-snapshot-" + subject.getName().getString() + ".txt");
            try {
                Files.writeString(snap, text, StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
                line(subject, "snapshot_file", "path", snap.toAbsolutePath());
            } catch (IOException e) {
                line(subject, "snapshot_file_error", "error", e.getMessage());
            }
        }
    }

    private static void appendPlayerState(FabricGraniteSkills plugin, ServerPlayer subject, StringBuilder out) {
        out.append("name=").append(subject.getName().getString()).append('\n');
        out.append("uuid=").append(subject.getUUID()).append('\n');
        out.append("entityId=").append(subject.getId()).append(" identityHash=").append(System.identityHashCode(subject)).append('\n');
        out.append("health=").append(subject.getHealth());
        var maxAttr = subject.getAttribute(Attributes.MAX_HEALTH);
        out.append(" maxHealth=").append(maxAttr == null ? -1 : maxAttr.getValue()).append('\n');
        out.append(" deadOrDying=").append(subject.isDeadOrDying()).append(" alive=").append(subject.isAlive()).append('\n');
        out.append("removed=").append(subject.isRemoved()).append(" pose=").append(pose(subject)).append('\n');
        out.append("gameMode=").append(subject.gameMode.getGameModeForPlayer()).append('\n');
        out.append("connection=").append(subject.connection == null ? "null" : "present").append('\n');
        MinecraftServer server = plugin.getServer();
        ServerPlayer listed = server == null ? null : server.getPlayerList().getPlayer(subject.getUUID());
        out.append("playerListRef=").append(listed == null ? "null" : listed.getId());
        out.append(" sameAsSubject=").append(listed == subject).append('\n');
        User user = plugin.getUserManager().getUser(subject.getUUID());
        if (user instanceof FabricUser fabricUser) {
            ServerPlayer bound = FabricUser.getPlayer(fabricUser);
            out.append("fabricUser=present boundEntityId=");
            out.append(bound == null ? "null" : bound.getId());
            out.append(" boundSameAsSubject=").append(bound == subject).append('\n');
            ServerPlayer live = FabricPlayerEntityRefs.livePlayer(plugin, subject.getUUID());
            out.append("livePlayerRef=").append(live == null ? "null" : live.getId());
            out.append(" liveSameAsSubject=").append(live == subject).append('\n');
        } else {
            out.append("fabricUser=absent\n");
        }
    }

    private static String pose(ServerPlayer player) {
        try {
            Pose p = player.getPose();
            return p == null ? "?" : p.name();
        } catch (Throwable t) {
            return "err";
        }
    }

    public static void onClientCommand(ServerPlayer player, String actionName, String phase) {
        line(player, "respawn_client_command_" + phase, "action", actionName);
        if ("enter".equals(phase) && "PERFORM_RESPAWN".equalsIgnoreCase(actionName)) {
            watchPackets(player);
        }
    }

    public static void onOutgoingPacket(ServerPlayer player, String packetSimpleName) {
        if (!shouldLogPacket(player.getUUID())) {
            return;
        }
        if (!isRespawnRelatedPacket(packetSimpleName)) {
            return;
        }
        line(player, "outgoing_packet", "packet", packetSimpleName, "health", player.getHealth(), "deadOrDying", player.isDeadOrDying());
    }

    private static boolean isRespawnRelatedPacket(String name) {
        if (name == null) {
            return false;
        }
        String n = name;
        return n.contains("Respawn")
                || n.contains("SetHealth")
                || n.contains("Health")
                || n.contains("EntityEvent")
                || n.contains("PlayerInfoUpdate")
                || n.contains("SetEntityData")
                || n.contains("GameEvent");
    }
}
