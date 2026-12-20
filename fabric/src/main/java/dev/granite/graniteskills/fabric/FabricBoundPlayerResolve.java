package dev.granite.graniteskills.fabric;

import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

/**
 * Chooses the in-world {@link ServerPlayer} for UI and messaging.
 * When {@code PlayerList} has an entry, it always wins over a cached bind (respawn / reconnect /
 * async load). When listed is absent (offline or transitional entity), the bind is kept.
 */
public final class FabricBoundPlayerResolve {

    private FabricBoundPlayerResolve() {
    }

    public static @Nullable ServerPlayer forUi(@Nullable ServerPlayer listed, @Nullable ServerPlayer bound) {
        return select(listed, bound);
    }

    /** True when both are non-null and not the same object (listed is live, bound is replaced). */
    public static boolean isStale(@Nullable ServerPlayer listed, @Nullable ServerPlayer bound) {
        return stale(listed, bound);
    }

    static <T> @Nullable T select(@Nullable T listed, @Nullable T bound) {
        if (listed != null) {
            return listed;
        }
        return bound;
    }

    static <T> boolean stale(@Nullable T listed, @Nullable T bound) {
        return listed != null && bound != null && bound != listed;
    }
}
