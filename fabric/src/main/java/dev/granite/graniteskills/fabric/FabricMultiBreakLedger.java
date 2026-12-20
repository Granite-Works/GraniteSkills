package dev.granite.graniteskills.fabric;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

/** Per-block multi-break reconciliation when enabled (probes / operator diagnostics). */
public final class FabricMultiBreakLedger {

    private static final AtomicBoolean ENABLED = new AtomicBoolean(false);

    private FabricMultiBreakLedger() {
    }

    public static void setEnabled(boolean enabled) {
        ENABLED.set(enabled);
    }

    public static boolean isEnabled() {
        return ENABLED.get();
    }

    public static void logSnapshot(ServerPlayer player, ServerLevel world, BlockPos origin, int snapCount) {
        if (!ENABLED.get()) {
            return;
        }
        line(
                "snapshot",
                player,
                origin,
                "-",
                false,
                false,
                snapCount,
                "snaps_captured",
                "-",
                0.0);
    }

    public static void logAttributed(ServerPlayer player, ServerLevel world, BlockPos pos, boolean inSnap) {
        if (!ENABLED.get()) {
            return;
        }
        line(
                "attributed",
                player,
                pos,
                "-",
                false,
                inSnap,
                inSnap ? 1 : 0,
                inSnap ? "player_break" : "not_in_snap",
                "-",
                0.0);
    }

    /** Operation hit {@code MAX_OPERATION_MEMBERS}; this break is not tracked (logged, not silently dropped). */
    public static void logCapacityRejected(ServerPlayer player, ServerLevel world, BlockPos pos) {
        if (!ENABLED.get()) {
            return;
        }
        line(
                "capacity",
                player,
                pos,
                "-",
                false,
                false,
                0,
                "operation_capacity_rejected",
                "-",
                0.0);
    }

    public static void logBatchHandoff(ServerPlayer player, ServerLevel world, BlockPos pos, int batchIndex) {
        if (!ENABLED.get()) {
            return;
        }
        line(
                "handoff",
                player,
                pos,
                "-",
                false,
                false,
                batchIndex,
                "operation_batch_handoff",
                "-",
                0.0);
    }

    public static void logSettleOutcome(
            ServerPlayer player,
            BlockPos pos,
            String blockPath,
            boolean wasPlaced,
            boolean attributed,
            boolean removed,
            String reason,
            String sourceId,
            double xp) {
        if (!ENABLED.get()) {
            return;
        }
        line("settle", player, pos, blockPath, wasPlaced, attributed, removed ? 1 : 0, reason, sourceId, xp);
    }

    public static void flush(ServerLevel world) {
        if (!ENABLED.get() || world == null) {
            return;
        }
        Path out = world.getServer().getServerDirectory().resolve("multi-break-ledger.csv");
        try {
            if (!LEDGER.isEmpty()) {
                List<String> rows = new ArrayList<>();
                rows.add(
                        "phase,player,x,y,z,block,was_placed,attributed,removed,reason,source_id,xp");
                rows.addAll(LEDGER);
                Files.write(out, rows);
            }
        } catch (IOException ignored) {
        }
    }

    public static void clear() {
        LEDGER.clear();
    }

    private static final List<String> LEDGER = new ArrayList<>();

    private static void line(
            String phase,
            ServerPlayer player,
            BlockPos pos,
            String block,
            boolean wasPlaced,
            boolean attributed,
            int removedFlag,
            String reason,
            String sourceId,
            double xp) {
        String row = phase
                + ','
                + player.getName().getString()
                + ','
                + pos.getX()
                + ','
                + pos.getY()
                + ','
                + pos.getZ()
                + ','
                + block
                + ','
                + wasPlaced
                + ','
                + attributed
                + ','
                + removedFlag
                + ','
                + reason
                + ','
                + sourceId
                + ','
                + xp;
        synchronized (LEDGER) {
            LEDGER.add(row);
        }
    }
}
