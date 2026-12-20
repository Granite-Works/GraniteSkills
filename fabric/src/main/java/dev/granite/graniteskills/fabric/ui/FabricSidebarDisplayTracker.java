package dev.granite.graniteskills.fabric.ui;

import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundSetDisplayObjectivePacket;
import net.minecraft.network.protocol.game.ClientboundSetObjectivePacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.scores.DisplaySlot;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Tracks which provider last bound the client SIDEBAR display slot so Granite does not clear or reclaim foreign HUDs.
 */
public final class FabricSidebarDisplayTracker {

    public enum Owner {
        NONE,
        GRANITE,
        FOREIGN
    }

    public record SidebarConnectionState(
            Owner displayOwner,
            String lastSidebarObjective,
            long lastSidebarPacketTick,
            int objectiveCreateCount,
            int objectiveRemoveCount,
            long lastForeignObjectiveTick,
            String lastForeignObjective) {}

    private static final Map<UUID, Owner> OWNER = new ConcurrentHashMap<>();
    private static final Map<UUID, String> LAST_FOREIGN_OBJECTIVE = new ConcurrentHashMap<>();
    private static final Map<UUID, SidebarConnectionState> CONNECTION = new ConcurrentHashMap<>();

    private FabricSidebarDisplayTracker() {
    }

    public static Owner owner(ServerPlayer player) {
        if (player == null) {
            return Owner.NONE;
        }
        return OWNER.getOrDefault(player.getUUID(), Owner.NONE);
    }

    public static SidebarConnectionState connectionState(UUID uuid) {
        return CONNECTION.getOrDefault(
                uuid,
                new SidebarConnectionState(Owner.NONE, "", 0L, 0, 0, 0L, ""));
    }

    public static void drop(ServerPlayer player) {
        if (player != null) {
            UUID uuid = player.getUUID();
            OWNER.remove(uuid);
            LAST_FOREIGN_OBJECTIVE.remove(uuid);
            CONNECTION.remove(uuid);
        }
    }

    public static void dropUuid(UUID uuid) {
        if (uuid != null) {
            OWNER.remove(uuid);
            LAST_FOREIGN_OBJECTIVE.remove(uuid);
            CONNECTION.remove(uuid);
        }
    }

    /**
     * Clears only stale FOREIGN tracking when the server confirms no foreign sidebar objective was ever bound
     * on this connection (join/load recovery — does not override a live foreign display).
     */
    public static void recoverStaleForeignIfNeeded(ServerPlayer player) {
        if (player == null) {
            return;
        }
        UUID uuid = player.getUUID();
        if (owner(player) != Owner.FOREIGN) {
            return;
        }
        SidebarConnectionState state = connectionState(uuid);
        if (state.lastSidebarPacketTick() > 0) {
            return;
        }
        if (!LAST_FOREIGN_OBJECTIVE.getOrDefault(uuid, "").isEmpty()) {
            return;
        }
        OWNER.put(uuid, Owner.NONE);
        CONNECTION.compute(
                uuid,
                (id, prev) -> {
                    SidebarConnectionState p = prev == null ? connectionState(id) : prev;
                    return new SidebarConnectionState(
                            Owner.NONE,
                            p.lastSidebarObjective(),
                            p.lastSidebarPacketTick(),
                            p.objectiveCreateCount(),
                            p.objectiveRemoveCount(),
                            p.lastForeignObjectiveTick(),
                            p.lastForeignObjective());
                });
    }

    /** Whether Granite may send SIDEBAR display binding for this player. */
    public static boolean mayBindGraniteDisplay(ServerPlayer player) {
        return player != null && owner(player) != Owner.FOREIGN;
    }

    public static void onOutgoingPacket(ServerPlayer player, Packet<?> packet) {
        if (player == null) {
            return;
        }
        long tick = currentTick(player);
        UUID uuid = player.getUUID();
        if (packet instanceof ClientboundSetObjectivePacket objectivePacket) {
            onObjectivePacket(uuid, objectivePacket, tick);
            return;
        }
        if (!(packet instanceof ClientboundSetDisplayObjectivePacket display)) {
            return;
        }
        if (display.getSlot() != DisplaySlot.SIDEBAR) {
            return;
        }
        String objectiveName = display.getObjectiveName();
        Owner nextOwner;
        if (FabricSidebarPacketContext.isGraniteOwned()) {
            if (objectiveName == null) {
                nextOwner = Owner.NONE;
            } else if (FabricGraniteSidebarScoreboard.isGraniteObjectiveName(objectiveName)) {
                nextOwner = Owner.GRANITE;
            } else {
                nextOwner = owner(player);
            }
        } else if (objectiveName == null) {
            nextOwner = Owner.NONE;
            LAST_FOREIGN_OBJECTIVE.remove(uuid);
        } else if (FabricGraniteSidebarScoreboard.isGraniteObjectiveName(objectiveName)) {
            nextOwner = Owner.GRANITE;
            LAST_FOREIGN_OBJECTIVE.remove(uuid);
        } else {
            nextOwner = Owner.FOREIGN;
            LAST_FOREIGN_OBJECTIVE.put(uuid, objectiveName);
        }
        OWNER.put(uuid, nextOwner);
        String sideName = objectiveName == null ? "" : objectiveName;
        CONNECTION.compute(
                uuid,
                (id, prev) -> {
                    SidebarConnectionState p =
                            prev == null ? new SidebarConnectionState(Owner.NONE, "", 0L, 0, 0, 0L, "") : prev;
                    return new SidebarConnectionState(
                            nextOwner,
                            sideName,
                            tick,
                            p.objectiveCreateCount(),
                            p.objectiveRemoveCount(),
                            nextOwner == Owner.FOREIGN ? tick : p.lastForeignObjectiveTick(),
                            nextOwner == Owner.FOREIGN ? sideName : p.lastForeignObjective());
                });
    }

    private static void onObjectivePacket(UUID uuid, ClientboundSetObjectivePacket packet, long tick) {
        if (packet.getMethod() == ClientboundSetObjectivePacket.METHOD_ADD) {
            CONNECTION.compute(
                    uuid,
                    (id, prev) -> bumpObjective(prev, tick, true));
            return;
        }
        if (packet.getMethod() == ClientboundSetObjectivePacket.METHOD_REMOVE) {
            String name = packet.getObjectiveName();
            CONNECTION.compute(
                    uuid,
                    (id, prev) -> bumpObjective(prev, tick, false));
            if (LAST_FOREIGN_OBJECTIVE.getOrDefault(uuid, "").equals(name)) {
                LAST_FOREIGN_OBJECTIVE.remove(uuid);
            }
        }
    }

    private static SidebarConnectionState bumpObjective(SidebarConnectionState prev, long tick, boolean create) {
        SidebarConnectionState p = prev == null ? new SidebarConnectionState(Owner.NONE, "", 0L, 0, 0, 0L, "") : prev;
        return new SidebarConnectionState(
                p.displayOwner(),
                p.lastSidebarObjective(),
                p.lastSidebarPacketTick(),
                create ? p.objectiveCreateCount() + 1 : p.objectiveCreateCount(),
                create ? p.objectiveRemoveCount() : p.objectiveRemoveCount() + 1,
                p.lastForeignObjectiveTick(),
                p.lastForeignObjective());
    }

    private static long currentTick(ServerPlayer player) {
        MinecraftServer server = player.level().getServer();
        return server == null ? 0L : server.getTickCount();
    }
}
