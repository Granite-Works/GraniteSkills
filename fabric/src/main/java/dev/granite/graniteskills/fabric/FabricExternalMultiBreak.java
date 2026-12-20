package dev.granite.graniteskills.fabric;

import dev.granite.graniteskills.api.skill.Skill;
import dev.granite.graniteskills.api.skill.Skills;
import dev.granite.graniteskills.api.source.SkillSource;
import dev.granite.graniteskills.api.source.type.BlockXpSource;
import dev.granite.graniteskills.common.config.Option;
import dev.granite.graniteskills.common.level.LevelManager;
import dev.granite.graniteskills.common.source.SourceTypes;
import dev.granite.graniteskills.common.user.User;
import dev.granite.graniteskills.fabric.region.FabricPlacedBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

/**
 * Awards XP for blocks the same player actually broke in a multi-break window (vein tools, etc.).
 * Cluster membership grows from attributable successful breaks; not from a fixed tree-size snapshot.
 */
public final class FabricExternalMultiBreak {

    /** Anti-abuse cap on tracked positions per operation (not a game tree height limit). */
    private static final int MAX_OPERATION_MEMBERS = 512;
    /**
     * Continue clusters via batch handoff before a single op grows so large that settle races ahead of
     * sustained breaks ({@code MAX_OPERATION_MEMBERS / 2}; not a raised cap).
     */
    private static final int CONTINUATION_HANDOFF_BATCH = MAX_OPERATION_MEMBERS / 2;
    private static final long AWARD_MEMORY_NANOS = 2_000_000_000L;
    private static final long PENDING_TTL_NANOS = 120_000_000_000L;
    private static final long SETTLE_INTERVAL_MS = 50L;
    private static final long SETTLE_QUIESCE_MS = 250L;
    /** Attribution count must be unchanged for this long before finalize (FallingTree breaks over multiple ticks). */
    private static final long SETTLE_STABLE_NANOS = TimeUnit.MILLISECONDS.toNanos(750L);
    /** Do not finalize an accepting batch while breaks are still arriving (manual columns / sustained FT). */
    private static final long ACTIVE_ATTRIBUTION_GUARD_NANOS = TimeUnit.SECONDS.toNanos(2L);
    private static final int SETTLE_MAX_ATTEMPTS = 40;
    private static final int MAX_TRACKED_ENTRIES = 4096;

    private static final ThreadLocal<Map<BlockPos, BlockState>> REMOVAL_STATE = new ThreadLocal<>();

    private static final ConcurrentHashMap<String, Long> AWARDED = new ConcurrentHashMap<>();
    private static final ConcurrentHashMap<String, Operation> OPERATIONS = new ConcurrentHashMap<>();
    private static final ConcurrentHashMap<String, Object> SETTLE_DEBOUNCE_LOCKS = new ConcurrentHashMap<>();
    private static final ConcurrentHashMap<String, Object> CLUSTER_HANDOFF_LOCKS = new ConcurrentHashMap<>();
    private static final ConcurrentHashMap<UUID, ChainTail> CHAIN_TAILS = new ConcurrentHashMap<>();
    private static final long CHAIN_TAIL_TTL_NANOS = 30_000_000_000L;

    public static volatile double lastVeinNotificationXp;
    public static volatile double lastSettleAwardedXp;

    public static void resetProbeDiagnostics() {
        lastVeinNotificationXp = 0.0;
        lastSettleAwardedXp = 0.0;
    }

    /** Resolves the player for cluster {@code removeBlock} when the execution stack is empty but a column tail is active. */
    public static ServerPlayer attributingPlayerFromChainTail(
            ServerLevel world, BlockPos pos, BlockState before) {
        if (world == null || pos == null || before == null || before.isAir()) {
            return null;
        }
        for (UUID playerId : CHAIN_TAILS.keySet()) {
            ServerPlayer player = world.getServer().getPlayerList().getPlayer(playerId);
            if (player == null) {
                continue;
            }
            ChainTail tail = CHAIN_TAILS.get(playerId);
            if (tail == null || before.getBlock() != tail.clusterBlock) {
                continue;
            }
            BlockPos anchor = BlockPos.of(tail.lastPosId);
            if (pos.getX() != anchor.getX() || pos.getZ() != anchor.getZ()) {
                continue;
            }
            if (Math.abs(pos.getY() - anchor.getY()) > 560) {
                continue;
            }
            Operation op = findOpenClusterOperation(player, world, pos, before.getBlock());
            if (op == null) {
                op = tryContinueChain(player, world, pos, before);
            }
            if (op != null && op.executionOpen && op.acceptingAttributes) {
                return player;
            }
        }
        return null;
    }

    public static boolean hasActiveOperations(UUID playerId) {
        if (playerId == null) {
            return false;
        }
        String prefix = playerId + "|";
        for (Operation op : OPERATIONS.values()) {
            if (!op.operationKey.startsWith(prefix)) {
                continue;
            }
            if (op.executionOpen && op.acceptingAttributes) {
                return true;
            }
            if (!op.notificationSent) {
                return true;
            }
            if (op.settleRunning) {
                return true;
            }
        }
        return false;
    }

    public static void rememberRemovalState(BlockPos pos, BlockState state) {
        Map<BlockPos, BlockState> map = REMOVAL_STATE.get();
        if (map == null) {
            map = new ConcurrentHashMap<>();
            REMOVAL_STATE.set(map);
        }
        map.put(pos.immutable(), state);
    }

    public static BlockState peekRemovalState(BlockPos pos) {
        Map<BlockPos, BlockState> map = REMOVAL_STATE.get();
        return map == null ? null : map.get(pos);
    }

    public static void forgetRemovalState(BlockPos pos) {
        Map<BlockPos, BlockState> map = REMOVAL_STATE.get();
        if (map != null) {
            map.remove(pos);
            if (map.isEmpty()) {
                REMOVAL_STATE.remove();
            }
        }
    }

    private FabricExternalMultiBreak() {
    }

    public static void purgeStaleState() {
        long now = System.nanoTime();
        AWARDED.entrySet().removeIf(e -> now - e.getValue() > AWARD_MEMORY_NANOS);
        OPERATIONS.entrySet()
                .removeIf(
                        e -> {
                            Operation op = e.getValue();
                            if (op.executionOpen || !op.notificationSent) {
                                return false;
                            }
                            return now - op.createdAtNanos > PENDING_TTL_NANOS;
                        });
        trimMap(AWARDED);
        trimMap(OPERATIONS);
    }

    public static void clearPlayer(UUID playerId) {
        if (playerId == null) {
            return;
        }
        String prefix = playerId + "|";
        AWARDED.keySet().removeIf(k -> k.startsWith(prefix));
        for (Operation op : OPERATIONS.values()) {
            if (!op.operationKey.startsWith(prefix)) {
                continue;
            }
            op.acceptingAttributes = false;
            op.handoffInProgress = false;
            op.boundPlayer = null;
            if (op.executionOpen) {
                finishExecution(op);
            }
        }
        OPERATIONS.entrySet().removeIf(e -> e.getKey().startsWith(prefix));
        SETTLE_DEBOUNCE_LOCKS.entrySet().removeIf(e -> e.getKey().startsWith(prefix));
        CHAIN_TAILS.remove(playerId);
    }

    /**
     * Opens a multi-break operation when the origin has eligible same-type neighbours.
     * Membership is expanded only through attributable successful breaks.
     */
    public static void preparePreBreakSnapshot(
            FabricGraniteSkills plugin,
            ServerPlayer player,
            ServerLevel world,
            BlockPos origin,
            BlockState originState) {
        if (player == null || world == null || origin == null || originState == null || originState.isAir()) {
            return;
        }
        if (findOperationForPos(player, world, origin) != null) {
            return;
        }
        if (findOpenClusterOperation(player, world, origin, originState.getBlock()) != null) {
            return;
        }
        refreshChainTailForOrigin(player, origin);
        ChainTail tail = CHAIN_TAILS.get(player.getUUID());
        if (chainTailAppliesNear(world, origin, originState, tail)) {
            if (findOpenClusterOperation(player, world, origin, originState.getBlock()) != null) {
                return;
            }
            if (tryContinueChain(player, world, origin, originState) != null) {
                return;
            }
        }
        if (!hasAdjacentSameBlock(world, origin, originState)) {
            return;
        }
        boolean checkReplace =
                plugin != null && plugin.configBoolean(Option.CHECK_BLOCK_REPLACE_ENABLED);
        boolean wasPlaced = checkReplace && FabricPlacedBlocks.isPlaced(world, origin);
        Snap originSnap = new Snap(origin.immutable(), originState, wasPlaced);

        SkillSource<BlockXpSource> match =
                plugin == null ? null : FabricBlockBreakHandler.findBreakSource(plugin, originState);
        Skill skill = match == null ? null : match.skill();
        String opKey = operationKey(player, world, origin);
        Operation op =
                OPERATIONS.computeIfAbsent(
                        opKey,
                        k -> new Operation(
                                k,
                                player.getUUID(),
                                world.dimension().identifier().toString(),
                                origin.asLong(),
                                skill,
                                originState.getBlock(),
                                null,
                                0));
        synchronized (op) {
            op.members.put(origin.asLong(), originSnap);
            op.executionOpen = true;
            op.acceptingAttributes = true;
            op.executionThreadId = Thread.currentThread().getId();
            op.boundPlayer = player;
        }
        FabricPlayerMultiBreakContext.beginExecution(player, world, opKey);
        if (plugin != null) {
            FabricMultiBreakLedger.logSnapshot(player, world, origin, 1);
        }
    }

    public static void onPlayerBlockBroken(ServerPlayer player, ServerLevel world, BlockPos pos) {
        BlockState state = peekRemovalState(pos);
        if (state == null && world != null) {
            state = world.getBlockState(pos);
        }
        onPlayerBlockBroken(player, world, pos, state);
    }

    public static void onPlayerBlockBroken(ServerPlayer player, ServerLevel world, BlockPos pos, BlockState state) {
        if (player == null || world == null || pos == null) {
            return;
        }
        if (state == null || state.isAir()) {
            BlockState remembered = peekRemovalState(pos);
            if (remembered != null && !remembered.isAir()) {
                state = remembered;
            } else {
                return;
            }
        }
        Operation op = resolveOperationForAttribution(player, world, pos, state);
        if (op == null) {
            return;
        }
        op = tryAttributeOperation(player, world, pos, state, op);
        if (op == null) {
            Operation continued = tryContinueChain(player, world, pos, state);
            if (continued != null) {
                op = tryAttributeOperation(player, world, pos, state, continued);
            }
        }
        if (op == null) {
            return;
        }
        long posId = pos.asLong();
        if (!op.attributedBreakIds.add(posId)) {
            return;
        }
        op.lastAttributionNanos = System.nanoTime();
        if (op.attributedBreakIds.size() == CONTINUATION_HANDOFF_BATCH && op.acceptingAttributes) {
            FabricGraniteSkills handoffPlugin = FabricGraniteSkills.getInstance();
            if (handoffPlugin != null) {
                Operation continued =
                        handoffToContinuationBatch(handoffPlugin, player, world, op, pos, state);
                if (continued != null) {
                    op = continued;
                }
            }
        }
        recordChainTail(op);
        boolean member = op.members.containsKey(posId);
        FabricMultiBreakLedger.logAttributed(player, world, pos, member);
        FabricGraniteSkills plugin = FabricGraniteSkills.getInstance();
        if (plugin != null) {
            scheduleDebouncedSettle(plugin, player, world, op);
        }
    }

    /**
     * Scans the column for remaining cluster blocks above the highest tracked position
     * (skips air gaps so unattributed breaks do not hide unfinished columns).
     */
    private static boolean columnContinuesAbove(ServerLevel world, Operation op) {
        if (world == null || op == null) {
            return false;
        }
        long topId = op.originPosId;
        for (long id : op.attributedBreakIds) {
            if (BlockPos.of(id).getY() > BlockPos.of(topId).getY()) {
                topId = id;
            }
        }
        ChainTail tail = CHAIN_TAILS.get(op.playerId);
        if (tail != null && tail.clusterBlock == op.clusterBlock) {
            BlockPos tailPos = BlockPos.of(tail.lastPosId);
            BlockPos top = BlockPos.of(topId);
            if (tailPos.getX() == top.getX() && tailPos.getZ() == top.getZ() && tailPos.getY() > top.getY()) {
                topId = tail.lastPosId;
            }
        }
        BlockPos top = BlockPos.of(topId);
        BlockPos cursor = top.above();
        int limitY = top.getY() + 560;
        while (cursor.getY() <= limitY) {
            BlockState state = world.getBlockState(cursor);
            if (state.getBlock() == op.clusterBlock) {
                return true;
            }
            if (!state.isAir()) {
                break;
            }
            cursor = cursor.above();
        }
        return false;
    }

    private static boolean shouldHandoffBeforeGrowth(Operation op, long posId) {
        if (op.members.containsKey(posId) || op.attributedBreakIds.contains(posId)) {
            return false;
        }
        return op.attributedBreakIds.size() >= CONTINUATION_HANDOFF_BATCH
                || op.members.size() >= CONTINUATION_HANDOFF_BATCH;
    }

    static Operation resolveOperationForAttribution(
            ServerPlayer player, ServerLevel world, BlockPos pos, BlockState state) {
        Operation op = findOperationForPos(player, world, pos);
        if (op != null && op.executionOpen && op.acceptingAttributes) {
            return op;
        }
        op = findOpenClusterOperation(player, world, pos, state.getBlock());
        if (op != null) {
            return op;
        }
        op = findOpenOperationForPlayer(player, world, pos);
        if (op != null) {
            return op;
        }
        refreshChainTailForOrigin(player, pos);
        return tryContinueChain(player, world, pos, state);
    }

    static boolean tryAttributeRemoval(
            ServerPlayer player, ServerLevel world, BlockPos pos, BlockState state, String operationKey) {
        Operation op = OPERATIONS.get(operationKey);
        if (op == null) {
            return false;
        }
        return tryAttributeOperation(player, world, pos, state, op) != null;
    }

    static Operation tryAttributeOperation(
            ServerPlayer player, ServerLevel world, BlockPos pos, BlockState state, Operation op) {
        if (op == null || !op.executionOpen || !op.acceptingAttributes || !op.playerId.equals(player.getUUID())) {
            return null;
        }
        long id = pos.asLong();
        if (op.isConnectedToCluster(world, pos)
                && state.getBlock() == op.clusterBlock
                && shouldHandoffBeforeGrowth(op, id)) {
            FabricGraniteSkills handoffEarly = FabricGraniteSkills.getInstance();
            if (handoffEarly != null) {
                Operation continued = handoffToContinuationBatch(handoffEarly, player, world, op, pos, state);
                if (continued != null) {
                    op = continued;
                }
            }
        }
        if (!op.attributedBreakIds.contains(id)
                && !op.members.containsKey(id)
                && (op.attributedBreakIds.size() >= MAX_OPERATION_MEMBERS
                        || op.members.size() >= MAX_OPERATION_MEMBERS)) {
            FabricGraniteSkills splitPlugin = FabricGraniteSkills.getInstance();
            if (splitPlugin != null) {
                compactSettledMembers(op);
                if (op.members.size() >= MAX_OPERATION_MEMBERS) {
                    String initial =
                            BuiltInRegistries.BLOCK.getKey(op.clusterBlock).getPath();
                    settleAttempt(splitPlugin, player, world, op.operationKey, "minecraft:" + initial, 0);
                    compactSettledMembers(op);
                }
                Operation split = handoffToContinuationBatch(splitPlugin, player, world, op, pos, state);
                if (split != null) {
                    op = split;
                } else {
                    FabricMultiBreakLedger.logCapacityRejected(player, world, pos);
                    return null;
                }
            }
        }
        if (!op.members.containsKey(id) && op.members.size() >= MAX_OPERATION_MEMBERS) {
            compactSettledMembers(op);
        }
        if (!op.members.containsKey(id) && op.members.size() >= MAX_OPERATION_MEMBERS) {
            FabricGraniteSkills plugin = FabricGraniteSkills.getInstance();
            if (plugin != null) {
                String initial =
                        BuiltInRegistries.BLOCK.getKey(op.clusterBlock).getPath();
                settleAttempt(plugin, player, world, op.operationKey, "minecraft:" + initial, 0);
                compactSettledMembers(op);
            }
        }
        if (!op.members.containsKey(id) && op.members.size() >= MAX_OPERATION_MEMBERS) {
            FabricGraniteSkills plugin = FabricGraniteSkills.getInstance();
            if (plugin == null) {
                FabricMultiBreakLedger.logCapacityRejected(player, world, pos);
                return null;
            }
            op = handoffToContinuationBatch(plugin, player, world, op, pos, state);
            if (op == null) {
                FabricMultiBreakLedger.logCapacityRejected(player, world, pos);
                return null;
            }
        }
        if (!op.admits(world, pos, state)) {
            boolean connected = op.isConnectedToCluster(world, pos) && state.getBlock() == op.clusterBlock;
            boolean atResourceBound = op.members.size() >= MAX_OPERATION_MEMBERS;
            boolean batchFull =
                    !op.attributedBreakIds.contains(id)
                            && op.attributedBreakIds.size() >= MAX_OPERATION_MEMBERS;
            if (connected && (atResourceBound || batchFull)) {
                FabricGraniteSkills handoffPlugin = FabricGraniteSkills.getInstance();
                if (handoffPlugin == null) {
                    FabricMultiBreakLedger.logCapacityRejected(player, world, pos);
                    return null;
                }
                compactSettledMembers(op);
                if (handoffPlugin != null && op.members.size() >= MAX_OPERATION_MEMBERS) {
                    String initial = BuiltInRegistries.BLOCK.getKey(op.clusterBlock).getPath();
                    settleAttempt(handoffPlugin, player, world, op.operationKey, "minecraft:" + initial, 0);
                    compactSettledMembers(op);
                }
                Operation continued = handoffToContinuationBatch(handoffPlugin, player, world, op, pos, state);
                if (continued == null || !continued.admits(world, pos, state)) {
                    FabricMultiBreakLedger.logCapacityRejected(player, world, pos);
                    return null;
                }
                op = continued;
            } else if (connected && !op.attributedBreakIds.contains(id)) {
                Operation continued = tryContinueChain(player, world, pos, state);
                if (continued == null) {
                    FabricGraniteSkills handoffPlugin = FabricGraniteSkills.getInstance();
                    if (handoffPlugin != null
                            && (op.attributedBreakIds.size() >= CONTINUATION_HANDOFF_BATCH
                                    || op.members.size() >= CONTINUATION_HANDOFF_BATCH)) {
                        continued = handoffToContinuationBatch(handoffPlugin, player, world, op, pos, state);
                    }
                }
                if (continued == null || !continued.admits(world, pos, state)) {
                    return null;
                }
                op = continued;
            } else {
                return null;
            }
        }
        boolean checkReplace =
                FabricGraniteSkills.getInstance() != null
                        && FabricGraniteSkills.getInstance().configBoolean(Option.CHECK_BLOCK_REPLACE_ENABLED);
        boolean wasPlaced = checkReplace && FabricPlacedBlocks.isPlaced(world, pos);
        op.members.putIfAbsent(id, new Snap(pos.immutable(), state, wasPlaced));
        return op;
    }

    static ServerPlayer findAttributingPlayerForRemoval(
            ServerLevel world, BlockPos pos, BlockState state, long threadId) {
        ServerPlayer match = null;
        long bestAttr = Long.MIN_VALUE;
        for (Operation op : OPERATIONS.values()) {
            if (!op.executionOpen || !op.acceptingAttributes || op.executionThreadId != threadId) {
                continue;
            }
            if (!world.dimension().identifier().toString().equals(op.dimension)) {
                continue;
            }
            ServerPlayer player = world.getServer().getPlayerList().getPlayer(op.playerId);
            if (player == null) {
                continue;
            }
            if (tryAttributeOperation(player, world, pos, state, op) == null) {
                continue;
            }
            if (match == null || op.lastAttributionNanos >= bestAttr) {
                bestAttr = op.lastAttributionNanos;
                match = player;
            }
        }
        return match;
    }

    public static void markBreakAwarded(ServerPlayer player, ServerLevel world, BlockPos pos) {
        remember(player, world, pos);
    }

    public static Operation findOperationByKey(String operationKey) {
        if (operationKey == null) {
            return null;
        }
        return OPERATIONS.get(operationKey);
    }

    public static Operation findOperationForPos(ServerPlayer player, ServerLevel world, BlockPos pos) {
        if (player == null || world == null || pos == null) {
            return null;
        }
        long posId = pos.asLong();
        String prefix = operationPrefix(player.getUUID(), world.dimension().identifier().toString());
        for (Operation op : OPERATIONS.values()) {
            if (!op.operationKey.startsWith(prefix)) {
                continue;
            }
            if (op.members.containsKey(posId) && (op.executionOpen || op.attributedBreakIds.contains(posId))) {
                return op;
            }
        }
        return null;
    }

    private static Operation findOpenClusterOperation(
            ServerPlayer player, ServerLevel world, BlockPos pos, Block clusterBlock) {
        if (player == null || world == null || pos == null || clusterBlock == null) {
            return null;
        }
        String prefix = operationPrefix(player.getUUID(), world.dimension().identifier().toString());
        ChainTail tail = CHAIN_TAILS.get(player.getUUID());
        Operation best = null;
        long bestAttr = Long.MIN_VALUE;
        for (Operation op : OPERATIONS.values()) {
            if (!op.operationKey.startsWith(prefix) || !op.executionOpen || !op.acceptingAttributes) {
                continue;
            }
            if (op.clusterBlock != clusterBlock) {
                continue;
            }
            if (tail != null && tail.clusterBlock == clusterBlock && op.chainId.equals(tail.chainId)) {
                if (op.isConnectedToCluster(world, pos) || op.attributedBreakIds.contains(pos.asLong())) {
                    if (op.lastAttributionNanos >= bestAttr) {
                        bestAttr = op.lastAttributionNanos;
                        best = op;
                    }
                }
            }
            if (op.isConnectedToCluster(world, pos)) {
                if (op.lastAttributionNanos >= bestAttr) {
                    bestAttr = op.lastAttributionNanos;
                    best = op;
                }
            }
        }
        return best;
    }

    private static Operation findOpenOperationForPlayer(
            ServerPlayer player, ServerLevel world, BlockPos pos) {
        String prefix = operationPrefix(player.getUUID(), world.dimension().identifier().toString());
        Operation fallback = null;
        long bestAttr = Long.MIN_VALUE;
        for (Operation op : OPERATIONS.values()) {
            if (!op.operationKey.startsWith(prefix) || !op.executionOpen || !op.acceptingAttributes) {
                continue;
            }
            if (pos != null) {
                long id = pos.asLong();
                if (op.members.containsKey(id) || op.attributedBreakIds.contains(id)) {
                    return op;
                }
                BlockState state = peekRemovalState(pos);
                if (state != null && op.admits(world, pos, state)) {
                    return op;
                }
            }
            if (op.lastAttributionNanos >= bestAttr) {
                bestAttr = op.lastAttributionNanos;
                fallback = op;
            }
        }
        return fallback;
    }

    public static void accumulateVeinNotification(Operation op, Skill skill, LevelManager.XpGainNotification gain) {
        if (op == null || gain == null || gain.xpGained() <= 0.0) {
            return;
        }
        synchronized (op) {
            if (op.skill == null && skill != null) {
                op.skill = skill;
            }
            op.pendingNotification = op.pendingNotification.add(gain);
        }
    }

    public static void onAwardedBreak(
            FabricGraniteSkills plugin, ServerPlayer player, ServerLevel world, BlockPos origin, BlockState originState) {
        if (plugin == null || player == null || world == null || origin == null || originState == null || originState.isAir()) {
            return;
        }
        Operation op = findOperationForPos(player, world, origin);
        if (op == null) {
            op = findOpenOperationForPlayer(player, world, origin);
        }
        if (op == null) {
            op = tryContinueChain(player, world, origin, originState);
        }
        if (op == null) {
            return;
        }
        Operation attributed = tryAttributeOperation(player, world, origin, originState, op);
        if (attributed == null) {
            Operation continued = tryContinueChain(player, world, origin, originState);
            if (continued != null) {
                attributed = tryAttributeOperation(player, world, origin, originState, continued);
            }
        }
        if (attributed == null) {
            return;
        }
        op = attributed;
        remember(player, world, origin);
        onPlayerBlockBroken(player, world, origin, originState);
        String initial = BuiltInRegistries.BLOCK.getKey(originState.getBlock()).toString();
        if (Skills.FORAGING.equals(op.skill)) {
            FabricXpDiagnostics.logFallingTreeEntry(
                    plugin,
                    player,
                    player.isShiftKeyDown(),
                    initial,
                    origin.toShortString(),
                    true,
                    op.members.size(),
                    "external-multi-break");
        } else {
            FabricXpDiagnostics.logMultiBreakEntry(
                    plugin,
                    player,
                    player.isShiftKeyDown(),
                    initial,
                    origin.toShortString(),
                    true,
                    op.members.size(),
                    "external-multi-break");
        }
        op.lastAttributionNanos = System.nanoTime();
        scheduleDebouncedSettle(plugin, player, world, op);
    }

    private static void scheduleDebouncedSettle(
            FabricGraniteSkills plugin, ServerPlayer player, ServerLevel world, Operation op) {
        if (plugin == null || player == null || world == null || op == null) {
            return;
        }
        String initial =
                BuiltInRegistries.BLOCK.getKey(op.clusterBlock).getPath();
        String opKey = op.operationKey;
        Object lock = SETTLE_DEBOUNCE_LOCKS.computeIfAbsent(opKey, k -> new Object());
        synchronized (lock) {
            op.settleScheduled = true;
            op.settleDebounceSeq++;
            long seq = op.settleDebounceSeq;
            plugin.getScheduler()
                    .scheduleSync(
                            () -> FabricPlayerMultiBreakContext.runDeferred(
                                    () -> {
                                        if (seq != op.settleDebounceSeq || op.settleRunning) {
                                            return;
                                        }
                                        if (System.nanoTime() - op.lastAttributionNanos
                                                < TimeUnit.MILLISECONDS.toNanos(SETTLE_QUIESCE_MS)) {
                                            scheduleDebouncedSettle(plugin, player, world, op);
                                            return;
                                        }
                                        op.settleRunning = true;
                                        try {
                                            settleAttempt(
                                                    plugin, player, world, opKey, "minecraft:" + initial, 0);
                                        } finally {
                                            op.settleRunning = false;
                                        }
                                    }),
                            SETTLE_QUIESCE_MS,
                            TimeUnit.MILLISECONDS);
        }
    }

    private static void settleAttempt(
            FabricGraniteSkills plugin,
            ServerPlayer player,
            ServerLevel world,
            String operationKey,
            String initial,
            int attempt) {
        Operation op = OPERATIONS.get(operationKey);
        if (player == null || op == null) {
            return;
        }
        User user = plugin.getUserManager().getUser(player.getUUID());
        if (user == null) {
            finishExecution(op);
            OPERATIONS.remove(operationKey);
            return;
        }
        int attributedStart = op.attributedBreakIds.size();
        int removed = 0;
        int matched = 0;
        int awarded = 0;
        int deduped = 0;
        int placedSkipped = 0;
        double settleXpSum = 0.0;
        boolean checkReplace = plugin.configBoolean(Option.CHECK_BLOCK_REPLACE_ENABLED);
        boolean needRetry = false;
        Skill skill = op.skill;
        if (skill == null) {
            finishExecution(op);
            OPERATIONS.remove(operationKey);
            return;
        }
        List<Long> attributed = new ArrayList<>(op.attributedBreakIds);
        for (long posId : attributed) {
            Snap snap = op.members.get(posId);
            if (snap == null) {
                BlockPos bp = BlockPos.of(posId);
                BlockState remembered = peekRemovalState(bp);
                if (remembered == null || remembered.isAir()) {
                    BlockState worldState = world.getBlockState(bp);
                    if (!worldState.isAir() && worldState.getBlock() == op.clusterBlock) {
                        remembered = worldState;
                    } else if (!worldState.isAir()) {
                        remembered = null;
                    }
                }
                if (remembered != null && !remembered.isAir()) {
                    boolean wasPlaced =
                            checkReplace && FabricPlacedBlocks.isPlaced(world, bp);
                    snap = new Snap(bp.immutable(), remembered, wasPlaced);
                    op.members.putIfAbsent(posId, snap);
                } else {
                    needRetry = true;
                    continue;
                }
            }
            String blockPath = BuiltInRegistries.BLOCK.getKey(snap.state().getBlock()).getPath();
            if (posId == op.chainBreakOriginPosId && op.batchIndex == 0) {
                FabricMultiBreakLedger.logSettleOutcome(
                        player,
                        snap.pos(),
                        blockPath,
                        snap.wasPlaced(),
                        true,
                        false,
                        "origin_handled_on_after",
                        "-",
                        0.0);
                continue;
            }
            if (op.terminalPlacedReject.contains(posId) || op.terminalSettled.contains(posId)) {
                continue;
            }
            if (!world.hasChunkAt(snap.pos)) {
                world.getChunk(snap.pos);
                needRetry = true;
                continue;
            }
            BlockState now = world.getBlockState(snap.pos);
            if (now.getBlock() == snap.state().getBlock()) {
                needRetry = true;
                FabricMultiBreakLedger.logSettleOutcome(
                        player,
                        snap.pos(),
                        blockPath,
                        snap.wasPlaced(),
                        true,
                        false,
                        "still_present",
                        "-",
                        0.0);
                continue;
            }
            removed++;
            SkillSource<BlockXpSource> match = FabricBlockBreakHandler.findBreakSource(plugin, snap.state());
            if (match == null || !skill.equals(match.skill())) {
                op.terminalSettled.add(posId);
                FabricMultiBreakLedger.logSettleOutcome(
                        player,
                        snap.pos(),
                        blockPath,
                        snap.wasPlaced(),
                        true,
                        true,
                        "no_matching_source",
                        "-",
                        0.0);
                continue;
            }
            matched++;
            if (snap.wasPlaced() && checkReplace) {
                BlockXpSource src = match.source();
                if (src.checkReplace()) {
                    op.terminalPlacedReject.add(posId);
                    op.terminalSettled.add(posId);
                    placedSkipped++;
                    FabricMultiBreakLedger.logSettleOutcome(
                            player,
                            snap.pos(),
                            blockPath,
                            true,
                            true,
                            true,
                            "placed_block_rejected",
                            src.getId().toString(),
                            0.0);
                    continue;
                }
            }
            if (alreadyAwarded(player, world, snap.pos())) {
                op.terminalSettled.add(posId);
                deduped++;
                FabricMultiBreakLedger.logSettleOutcome(
                        player,
                        snap.pos(),
                        blockPath,
                        snap.wasPlaced(),
                        true,
                        true,
                        "deduped",
                        match.source().getId().toString(),
                        0.0);
                continue;
            }
            if (FabricXpHandlerUtil.shouldBlockXp(plugin, player, skill, SourceTypes.BLOCK)) {
                op.terminalSettled.add(posId);
                FabricMultiBreakLedger.logSettleOutcome(
                        player,
                        snap.pos(),
                        blockPath,
                        snap.wasPlaced(),
                        true,
                        true,
                        "xp_blocked",
                        match.source().getId().toString(),
                        0.0);
                continue;
            }
            BlockXpSource source = match.source();
            double blocksMult =
                    FabricBlockLevelerHelper.getBlocksBroken(world, snap.pos(), snap.state(), source, plugin);
            double xp = FabricBlockStateMatcher.awardedBreakXp(snap.state(), source) * blocksMult;
            if (xp <= 0.0) {
                op.terminalSettled.add(posId);
                FabricMultiBreakLedger.logSettleOutcome(
                        player,
                        snap.pos(),
                        blockPath,
                        snap.wasPlaced(),
                        true,
                        true,
                        "zero_xp",
                        source.getId().toString(),
                        0.0);
                continue;
            }
            if (!FabricXpAwardGuard.claim(
                    player.getUUID(), source.getId().toString(), snap.pos(), world.dimension().identifier().toString(), "break")) {
                op.terminalSettled.add(posId);
                deduped++;
                FabricMultiBreakLedger.logSettleOutcome(
                        player,
                        snap.pos(),
                        blockPath,
                        snap.wasPlaced(),
                        true,
                        true,
                        "claim_deduped",
                        source.getId().toString(),
                        0.0);
                continue;
            }
            remember(player, world, snap.pos());
            var gain = plugin.getLevelManager().addXpWithoutNotification(user, skill, source, xp);
            accumulateVeinNotification(op, skill, gain);
            op.terminalSettled.add(posId);
            if (gain.xpGained() > 0.0) {
                awarded++;
                settleXpSum += gain.xpGained();
                FabricMultiBreakLedger.logSettleOutcome(
                        player,
                        snap.pos(),
                        blockPath,
                        snap.wasPlaced(),
                        true,
                        true,
                        "awarded",
                        source.getId().toString(),
                        gain.xpGained());
            } else {
                FabricMultiBreakLedger.logSettleOutcome(
                        player,
                        snap.pos(),
                        blockPath,
                        snap.wasPlaced(),
                        true,
                        true,
                        "xp_cancelled",
                        source.getId().toString(),
                        0.0);
            }
        }
        if (needRetry) {
            if (attempt + 1 < SETTLE_MAX_ATTEMPTS) {
                plugin.getScheduler()
                        .scheduleSync(
                                () -> FabricPlayerMultiBreakContext.runDeferred(
                                        () -> settleAttempt(
                                                plugin, player, world, operationKey, initial, attempt + 1)),
                                SETTLE_INTERVAL_MS,
                                TimeUnit.MILLISECONDS);
                return;
            }
            if (op.executionOpen
                    && (op.acceptingAttributes
                            || !op.isFullySettled()
                            || System.nanoTime() - op.lastAttributionNanos
                                    < ACTIVE_ATTRIBUTION_GUARD_NANOS)) {
                scheduleDebouncedSettle(plugin, player, world, op);
                return;
            }
        }
        int attributedNow = op.attributedBreakIds.size();
        boolean closedBatch = !op.acceptingAttributes;
        if (!closedBatch && attributedNow > 1 && awarded == 0 && removed == 0 && needRetry) {
            scheduleDebouncedSettle(plugin, player, world, op);
            return;
        }
        if (!closedBatch) {
            if (System.nanoTime() - op.lastAttributionNanos < ACTIVE_ATTRIBUTION_GUARD_NANOS) {
                scheduleDebouncedSettle(plugin, player, world, op);
                return;
            }
            if (attributedNow >= CONTINUATION_HANDOFF_BATCH && !op.isFullySettled()) {
                scheduleDebouncedSettle(plugin, player, world, op);
                return;
            }
            if (!op.isFullySettled()) {
                scheduleDebouncedSettle(plugin, player, world, op);
                return;
            }
            if (attributedNow >= CONTINUATION_HANDOFF_BATCH && columnContinuesAbove(world, op)) {
                scheduleDebouncedSettle(plugin, player, world, op);
                return;
            }
            if (attributedNow != op.settleStableAttributedSize) {
                op.settleStableAttributedSize = attributedNow;
                op.settleStableAtNanos = System.nanoTime();
            }
            boolean attributionStable =
                    System.nanoTime() - op.settleStableAtNanos >= SETTLE_STABLE_NANOS;
            if (!attributionStable
                    || System.nanoTime() - op.lastAttributionNanos
                            < TimeUnit.MILLISECONDS.toNanos(SETTLE_QUIESCE_MS)
                    || attributedNow > attributedStart) {
                scheduleDebouncedSettle(plugin, player, world, op);
                return;
            }
        } else if (!op.isFullySettled()) {
            scheduleDebouncedSettle(plugin, player, world, op);
            return;
        }
        if (!closedBatch
                && op.attributedBreakIds.size() >= CONTINUATION_HANDOFF_BATCH
                && columnContinuesAbove(world, op)) {
            scheduleDebouncedSettle(plugin, player, world, op);
            return;
        }
        FabricXpDiagnostics.logMultiBreakWindow(
                plugin,
                player,
                skill,
                initial,
                op.members.size(),
                removed,
                matched,
                awarded,
                deduped,
                placedSkipped,
                "external-multi-break");
        LevelManager.XpGainNotification notify;
        synchronized (op) {
            notify = op.pendingNotification;
        }
        if (!op.notificationSent) {
            op.notificationSent = true;
            double uiXp = Math.max(notify.xpGained(), settleXpSum);
            if (hasLaterChainBatch(op)) {
                if (notify.xpGained() > 0.0) {
                    forwardPendingNotification(op, notify);
                } else if (uiXp > 0.0) {
                    lastVeinNotificationXp = uiXp;
                    lastSettleAwardedXp = settleXpSum;
                    plugin.getLevelManager().sendXpGainNotification(user, skill, uiXp, notify.income());
                }
            } else if (uiXp > 0.0) {
                lastVeinNotificationXp = uiXp;
                lastSettleAwardedXp = settleXpSum;
                plugin.getLevelManager().sendXpGainNotification(user, skill, uiXp, notify.income());
            }
        }
        op.handoffInProgress = false;
        recordChainTail(op);
        finishExecution(op);
        OPERATIONS.remove(operationKey);
        SETTLE_DEBOUNCE_LOCKS.remove(operationKey);
        FabricMultiBreakLedger.flush(world);
    }

    private record ChainTail(
            UUID chainId, Block clusterBlock, Skill skill, int lastBatchIndex, long lastPosId, long updatedNanos) {}

    private static void recordChainTail(Operation op) {
        long anchor = op.originPosId;
        for (long id : op.attributedBreakIds) {
            if (BlockPos.of(id).getY() > BlockPos.of(anchor).getY()) {
                anchor = id;
            }
        }
        Skill tailSkill = op.skill;
        if (tailSkill == null) {
            FabricGraniteSkills plugin = FabricGraniteSkills.getInstance();
            if (plugin != null) {
                BlockState anchorState = peekRemovalState(BlockPos.of(anchor));
                if (anchorState == null || anchorState.isAir()) {
                    anchorState = op.clusterBlock.defaultBlockState();
                }
                SkillSource<BlockXpSource> match = FabricBlockBreakHandler.findBreakSource(plugin, anchorState);
                if (match != null) {
                    tailSkill = match.skill();
                    op.skill = tailSkill;
                }
            }
        }
        CHAIN_TAILS.put(
                op.playerId,
                new ChainTail(
                        op.chainId,
                        op.clusterBlock,
                        tailSkill,
                        op.batchIndex,
                        anchor,
                        System.nanoTime()));
    }

    private static boolean chainTailAppliesNear(ServerLevel world, BlockPos pos, BlockState state, ChainTail tail) {
        if (tail == null || state.getBlock() != tail.clusterBlock) {
            return false;
        }
        if (System.nanoTime() - tail.updatedNanos > CHAIN_TAIL_TTL_NANOS) {
            return false;
        }
        BlockPos anchor = BlockPos.of(tail.lastPosId);
        if (anchor.getX() != pos.getX() || anchor.getZ() != pos.getZ()) {
            return false;
        }
        int dy = Math.abs(pos.getY() - anchor.getY());
        if (dy > 560) {
            return false;
        }
        // Sustained column breaks: only the block below may already be air; do not require other neighbours.
        if (dy <= 1) {
            return true;
        }
        return hasAdjacentSameBlock(world, pos, state);
    }

    private static void refreshChainTailForOrigin(ServerPlayer player, BlockPos origin) {
        ChainTail tail = CHAIN_TAILS.get(player.getUUID());
        if (tail == null) {
            return;
        }
        BlockPos anchor = BlockPos.of(tail.lastPosId);
        if (anchor.getX() != origin.getX()
                || anchor.getZ() != origin.getZ()
                || Math.abs(origin.getY() - anchor.getY()) > 560) {
            CHAIN_TAILS.remove(player.getUUID());
        }
    }

    private static Operation tryContinueChain(
            ServerPlayer player, ServerLevel world, BlockPos pos, BlockState state) {
        if (player == null || world == null || pos == null || state == null || state.isAir()) {
            return null;
        }
        refreshChainTailForOrigin(player, pos);
        ChainTail tail = CHAIN_TAILS.get(player.getUUID());
        if (tail == null || !chainTailAppliesNear(world, pos, state, tail)) {
            return null;
        }
        FabricGraniteSkills plugin = FabricGraniteSkills.getInstance();
        if (plugin == null) {
            return null;
        }
        Skill skill = tail.skill;
        if (skill == null) {
            SkillSource<BlockXpSource> match = FabricBlockBreakHandler.findBreakSource(plugin, state);
            skill = match == null ? null : match.skill();
        }
        if (skill == null) {
            return null;
        }
        Operation prior =
                new Operation(
                        "chain-tail",
                        player.getUUID(),
                        world.dimension().identifier().toString(),
                        pos.asLong(),
                        skill,
                        tail.clusterBlock,
                        tail.chainId,
                        tail.lastBatchIndex);
        return openContinuationBatch(plugin, player, world, pos, state, prior);
    }

    private static String clusterHandoffLockKey(UUID playerId, String dimension, Block clusterBlock) {
        return playerId + "|" + dimension + "|cluster|" + BuiltInRegistries.BLOCK.getKey(clusterBlock);
    }

    /** Drops terminal snapshots so the member map stays bounded; attribution history is retained. */
    private static void compactSettledMembers(Operation op) {
        if (op == null) {
            return;
        }
        op.members.keySet()
                .removeIf(
                        memberId ->
                                memberId != op.originPosId
                                        && (op.terminalSettled.contains(memberId)
                                                || op.terminalPlacedReject.contains(memberId)));
    }

    private static boolean hasLaterChainBatch(Operation op) {
        if (op == null) {
            return false;
        }
        for (Operation other : OPERATIONS.values()) {
            if (other == op) {
                continue;
            }
            if (!op.playerId.equals(other.playerId) || !op.chainId.equals(other.chainId)) {
                continue;
            }
            if (!op.dimension.equals(other.dimension)) {
                continue;
            }
            if (other.batchIndex > op.batchIndex) {
                return true;
            }
        }
        return false;
    }

    private static void forwardPendingNotification(Operation from, LevelManager.XpGainNotification gain) {
        if (from == null || gain == null || gain.xpGained() <= 0.0) {
            return;
        }
        Operation later = null;
        int best = from.batchIndex;
        for (Operation other : OPERATIONS.values()) {
            if (!from.playerId.equals(other.playerId) || !from.chainId.equals(other.chainId)) {
                continue;
            }
            if (!from.dimension.equals(other.dimension)) {
                continue;
            }
            if (other.batchIndex > best) {
                best = other.batchIndex;
                later = other;
            }
        }
        if (later != null) {
            synchronized (later) {
                later.pendingNotification = later.pendingNotification.add(gain);
            }
        }
    }

    private static Operation handoffToContinuationBatch(
            FabricGraniteSkills plugin,
            ServerPlayer player,
            ServerLevel world,
            Operation full,
            BlockPos pos,
            BlockState state) {
        String lockKey = clusterHandoffLockKey(player.getUUID(), full.dimension, full.clusterBlock);
        Object lock = CLUSTER_HANDOFF_LOCKS.computeIfAbsent(lockKey, k -> new Object());
        synchronized (lock) {
            if (!full.acceptingAttributes) {
                return findOpenClusterOperation(player, world, pos, full.clusterBlock);
            }
            full.acceptingAttributes = false;
            full.handoffInProgress = true;
            recordChainTail(full);
            scheduleDebouncedSettle(plugin, player, world, full);
            FabricPlayerMultiBreakContext.endExecution(player, full.operationKey);
            Operation next = openContinuationBatch(plugin, player, world, pos, state, full);
            seedContinuationBridge(full, next);
            return next;
        }
    }

    /** Keeps vertical/chain clusters connected after handoff when neighbour blocks are already air. */
    private static void seedContinuationBridge(Operation prior, Operation next) {
        if (prior == null || next == null) {
            return;
        }
        ChainTail tail = CHAIN_TAILS.get(next.playerId);
        long bridgeId = tail != null ? tail.lastPosId : prior.originPosId;
        if (bridgeId == next.originPosId) {
            return;
        }
        Snap bridge = prior.members.get(bridgeId);
        if (bridge == null) {
            BlockPos bp = BlockPos.of(bridgeId);
            BlockState remembered = peekRemovalState(bp);
            if (remembered != null && !remembered.isAir() && remembered.getBlock() == next.clusterBlock) {
                bridge = new Snap(bp.immutable(), remembered, false);
            }
        }
        if (bridge != null) {
            next.members.putIfAbsent(bridgeId, bridge);
        }
    }

    private static Operation openContinuationBatch(
            FabricGraniteSkills plugin,
            ServerPlayer player,
            ServerLevel world,
            BlockPos origin,
            BlockState originState,
            Operation prior) {
        boolean checkReplace = plugin.configBoolean(Option.CHECK_BLOCK_REPLACE_ENABLED);
        boolean wasPlaced = checkReplace && FabricPlacedBlocks.isPlaced(world, origin);
        Snap originSnap = new Snap(origin.immutable(), originState, wasPlaced);
        int batchIndex = prior.batchIndex + 1;
        String opKey = operationKey(player, world, origin);
        UUID chain = prior.chainId;
        Operation op =
                new Operation(
                        opKey,
                        player.getUUID(),
                        world.dimension().identifier().toString(),
                        origin.asLong(),
                        prior.chainBreakOriginPosId,
                        prior.skill,
                        prior.clusterBlock,
                        chain,
                        batchIndex);
        synchronized (op) {
            op.members.put(origin.asLong(), originSnap);
            op.executionOpen = true;
            op.acceptingAttributes = true;
            op.executionThreadId = Thread.currentThread().getId();
            op.boundPlayer = player;
            if (batchIndex > 0) {
                op.pendingNotification = prior.pendingNotification;
            }
        }
        OPERATIONS.put(opKey, op);
        FabricPlayerMultiBreakContext.beginExecution(player, world, opKey);
        if (batchIndex > 0) {
            FabricMultiBreakLedger.logBatchHandoff(player, world, origin, batchIndex);
        }
        FabricMultiBreakLedger.logSnapshot(player, world, origin, 1);
        return op;
    }

    private static void finishExecution(Operation op) {
        if (op == null) {
            return;
        }
        op.executionOpen = false;
        FabricGraniteSkills plugin = FabricGraniteSkills.getInstance();
        if (plugin == null) {
            return;
        }
        ServerPlayer player = op.boundPlayer;
        if (player == null || !player.getUUID().equals(op.playerId)) {
            player = plugin.getServer().getPlayerList().getPlayer(op.playerId);
        }
        if (player != null) {
            FabricPlayerMultiBreakContext.endExecution(player, op.operationKey);
        } else {
            FabricPlayerMultiBreakContext.endExecutionForPlayerId(op.playerId, op.operationKey);
        }
    }

    private static boolean hasAdjacentSameBlock(ServerLevel world, BlockPos origin, BlockState originState) {
        Block block = originState.getBlock();
        for (Direction direction : Direction.values()) {
            if (world.getBlockState(origin.relative(direction)).getBlock() == block) {
                return true;
            }
        }
        return false;
    }

    private static void remember(ServerPlayer player, ServerLevel world, BlockPos pos) {
        AWARDED.put(key(player, world, pos), System.nanoTime());
        purgeStaleState();
    }

    private static boolean alreadyAwarded(ServerPlayer player, ServerLevel world, BlockPos pos) {
        String id = key(player, world, pos);
        Long at = AWARDED.get(id);
        if (at == null) {
            return false;
        }
        if (System.nanoTime() - at > AWARD_MEMORY_NANOS) {
            AWARDED.remove(id, at);
            return false;
        }
        return true;
    }

    private static String operationKey(ServerPlayer player, ServerLevel world, BlockPos origin) {
        return player.getUUID() + "|" + world.dimension().identifier() + "|op|" + origin.asLong();
    }

    private static String operationPrefix(UUID playerId, String dimension) {
        return playerId + "|" + dimension + "|op|";
    }

    private static String key(ServerPlayer player, ServerLevel world, BlockPos pos) {
        return player.getUUID() + "|" + world.dimension().identifier() + "|" + pos.asLong();
    }

    private static <V> void trimMap(ConcurrentHashMap<String, V> map) {
        int size = map.size();
        if (size <= MAX_TRACKED_ENTRIES) {
            return;
        }
        int toDrop = size - MAX_TRACKED_ENTRIES;
        Iterator<String> it = map.keySet().iterator();
        while (toDrop > 0 && it.hasNext()) {
            it.next();
            it.remove();
            toDrop--;
        }
    }

    private record Snap(BlockPos pos, BlockState state, boolean wasPlaced) {}

    static final class Operation {
        final String operationKey;
        final UUID playerId;
        final String dimension;
        final long originPosId;
        /** Player {@code destroyBlock} origin for the chain; only batch 0 skips settle XP there (AFTER path). */
        final long chainBreakOriginPosId;
        final Block clusterBlock;
        final UUID chainId;
        final int batchIndex;
        Skill skill;
        final Map<Long, Snap> members = new ConcurrentHashMap<>();
        final Set<Long> attributedBreakIds = ConcurrentHashMap.newKeySet();
        final Set<Long> terminalPlacedReject = ConcurrentHashMap.newKeySet();
        final Set<Long> terminalSettled = ConcurrentHashMap.newKeySet();
        final long createdAtNanos;
        volatile boolean executionOpen;
        volatile long executionThreadId;
        volatile boolean settleScheduled;
        volatile long settleDebounceSeq;
        volatile long lastAttributionNanos;
        volatile boolean settleRunning;
        volatile boolean notificationSent;
        volatile boolean acceptingAttributes = true;
        volatile boolean handoffInProgress;
        volatile int settleStableAttributedSize;
        volatile long settleStableAtNanos;
        volatile ServerPlayer boundPlayer;
        LevelManager.XpGainNotification pendingNotification = LevelManager.XpGainNotification.none();

        Operation(
                String operationKey,
                UUID playerId,
                String dimension,
                long originPosId,
                Skill skill,
                Block clusterBlock,
                UUID chainId,
                int batchIndex) {
            this(operationKey, playerId, dimension, originPosId, originPosId, skill, clusterBlock, chainId, batchIndex);
        }

        Operation(
                String operationKey,
                UUID playerId,
                String dimension,
                long originPosId,
                long chainBreakOriginPosId,
                Skill skill,
                Block clusterBlock,
                UUID chainId,
                int batchIndex) {
            this.operationKey = operationKey;
            this.playerId = playerId;
            this.dimension = dimension;
            this.originPosId = originPosId;
            this.chainBreakOriginPosId = chainBreakOriginPosId;
            this.skill = skill;
            this.clusterBlock = clusterBlock;
            this.chainId = chainId == null ? UUID.randomUUID() : chainId;
            this.batchIndex = batchIndex;
            this.createdAtNanos = System.nanoTime();
        }

        int attributedMemberCount() {
            return attributedBreakIds.size();
        }

        boolean isFullySettled() {
            for (long id : attributedBreakIds) {
                if (id == chainBreakOriginPosId && batchIndex == 0) {
                    continue;
                }
                if (!terminalSettled.contains(id) && !terminalPlacedReject.contains(id)) {
                    return false;
                }
            }
            return true;
        }

        boolean admits(ServerLevel world, BlockPos pos, BlockState state) {
            if (!executionOpen) {
                return false;
            }
            if (state.getBlock() != clusterBlock) {
                return false;
            }
            long id = pos.asLong();
            if (members.containsKey(id)) {
                return true;
            }
            if (members.size() >= MAX_OPERATION_MEMBERS) {
                return false;
            }
            return isConnectedToCluster(world, pos);
        }

        boolean admitsForHandoffContinuation(ServerLevel world, BlockPos pos, BlockState state) {
            if (!executionOpen || !acceptingAttributes) {
                return false;
            }
            if (state.getBlock() != clusterBlock) {
                return false;
            }
            return isConnectedToCluster(world, pos);
        }

        /** Same-type neighbour link to origin, a tracked member, prior attribution, or a still-present log. */
        boolean isConnectedToCluster(ServerLevel world, BlockPos pos) {
            if (pos.asLong() == originPosId) {
                return true;
            }
            ChainTail tail = CHAIN_TAILS.get(playerId);
            if (tail != null && tail.clusterBlock == clusterBlock) {
                BlockPos anchor = BlockPos.of(tail.lastPosId);
                if (pos.getX() == anchor.getX()
                        && pos.getZ() == anchor.getZ()
                        && Math.abs(pos.getY() - anchor.getY()) <= 560
                        && Math.abs(pos.getY() - anchor.getY()) <= 1) {
                    return true;
                }
            }
            for (Direction direction : Direction.values()) {
                BlockPos next = pos.relative(direction);
                long nextId = next.asLong();
                if (members.containsKey(nextId) || attributedBreakIds.contains(nextId) || nextId == originPosId) {
                    return true;
                }
                BlockState neighbour = world.getBlockState(next);
                if (neighbour.getBlock() == clusterBlock) {
                    return true;
                }
            }
            return false;
        }

    }
}
