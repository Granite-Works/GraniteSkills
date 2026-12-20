package dev.granite.graniteskills.fabric;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Execution-scoped attribution for cluster mods (e.g. FallingTree {@code removeBlock}).
 * A frame is tied to an operation key; open operations are tracked per player until {@code endExecution}.
 */
public final class FabricPlayerMultiBreakContext {

    private static final ThreadLocal<Deque<Frame>> EXECUTION_STACK = ThreadLocal.withInitial(ArrayDeque::new);
    private static final ConcurrentHashMap<UUID, Set<String>> OPEN_OPERATION_KEYS = new ConcurrentHashMap<>();

    private FabricPlayerMultiBreakContext() {
    }

    public static void beginExecution(ServerPlayer player, ServerLevel world, String operationKey) {
        if (player == null || world == null || operationKey == null) {
            return;
        }
        EXECUTION_STACK.get().push(new Frame(player, world.dimension().identifier().toString(), operationKey));
        OPEN_OPERATION_KEYS.computeIfAbsent(player.getUUID(), k -> ConcurrentHashMap.newKeySet()).add(operationKey);
    }

    public static void endExecutionForPlayerId(UUID playerId, String operationKey) {
        if (playerId == null || operationKey == null) {
            return;
        }
        Set<String> keys = OPEN_OPERATION_KEYS.get(playerId);
        if (keys != null) {
            keys.remove(operationKey);
            if (keys.isEmpty()) {
                OPEN_OPERATION_KEYS.remove(playerId);
            }
        }
        Deque<Frame> stack = EXECUTION_STACK.get();
        stack.removeIf(frame -> frame.operationKey().equals(operationKey));
        if (stack.isEmpty()) {
            EXECUTION_STACK.remove();
        }
    }

    public static void endExecution(ServerPlayer player, String operationKey) {
        if (player == null || operationKey == null) {
            return;
        }
        Deque<Frame> stack = EXECUTION_STACK.get();
        stack.removeIf(frame -> frame.operationKey().equals(operationKey));
        if (stack.isEmpty()) {
            EXECUTION_STACK.remove();
        }
        Set<String> keys = OPEN_OPERATION_KEYS.get(player.getUUID());
        if (keys != null) {
            keys.remove(operationKey);
            if (keys.isEmpty()) {
                OPEN_OPERATION_KEYS.remove(player.getUUID());
            }
        }
    }

    public static void runDeferred(Runnable runnable) {
        if (runnable == null) {
            return;
        }
        Deque<Frame> snapshot = new ArrayDeque<>(EXECUTION_STACK.get());
        try {
            runnable.run();
        } finally {
            EXECUTION_STACK.set(snapshot);
        }
    }

    public static boolean hasOpenExecution(UUID playerId) {
        if (playerId == null) {
            return false;
        }
        Set<String> keys = OPEN_OPERATION_KEYS.get(playerId);
        return keys != null && !keys.isEmpty();
    }

    /**
     * Resolves the player for a successful {@code removeBlock} when an execution frame or open operation applies.
     */
    public static ServerPlayer attributingPlayer(ServerLevel world, BlockPos pos, BlockState stateBeforeRemoval) {
        if (world == null || pos == null || stateBeforeRemoval == null || stateBeforeRemoval.isAir()) {
            return null;
        }
        Frame top = EXECUTION_STACK.get().peek();
        if (top != null && world.dimension().identifier().toString().equals(top.dimension())) {
            ServerPlayer stacked = resolvePlayer(top, world);
            FabricExternalMultiBreak.Operation bound =
                    FabricExternalMultiBreak.findOperationByKey(top.operationKey());
            if (bound == null || !bound.executionOpen || !bound.acceptingAttributes) {
                if (stacked != null) {
                    endExecution(stacked, top.operationKey());
                } else {
                    endExecutionForPlayerId(top.playerId(), top.operationKey());
                }
            } else if (stacked != null
                    && FabricExternalMultiBreak.tryAttributeRemoval(stacked, world, pos, stateBeforeRemoval, top.operationKey())) {
                return stacked;
            }
        }
        long threadId = Thread.currentThread().getId();
        return FabricExternalMultiBreak.findAttributingPlayerForRemoval(world, pos, stateBeforeRemoval, threadId);
    }

    private static ServerPlayer resolvePlayer(Frame frame, ServerLevel world) {
        ServerPlayer player = frame.player();
        if (player != null && player.isAlive()) {
            return player;
        }
        return world.getServer().getPlayerList().getPlayer(frame.playerId());
    }

    private record Frame(ServerPlayer player, String dimension, String operationKey) {
        UUID playerId() {
            return player.getUUID();
        }
    }
}
