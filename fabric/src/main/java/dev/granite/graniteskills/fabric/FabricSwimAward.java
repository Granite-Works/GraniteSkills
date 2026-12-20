package dev.granite.graniteskills.fabric;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;

/**
 * Vanilla {@code swim_one_cm} tracks sprint-swimming distance; on dedicated servers client movement
 * often does not increment the stat (same class of issue as {@link FabricJumpingXpHandler}).
 */
public final class FabricSwimAward {

    /** Vanilla awards integer centimeters; cap per tick to limit teleport exploit. */
    public static final int MAX_CM_PER_TICK = 120;

    private FabricSwimAward() {
    }

    /**
     * @return true when distance in this tick should count toward {@code minecraft:swim_one_cm}
     */
    public static boolean countsForSwimOneCm(ServerPlayer player) {
        if (player == null || player.isSpectator() || player.isPassenger() || player.getAbilities().flying) {
            return false;
        }
        if (player.isSwimming() && player.isSprinting()) {
            return true;
        }
        boolean fluidWater = player.isInWater() || player.isUnderWater();
        if (!fluidWater) {
            var box = player.getBoundingBox();
            int minX = (int) Math.floor(box.minX);
            int maxX = (int) Math.floor(box.maxX);
            int minY = (int) Math.floor(box.minY);
            int maxY = (int) Math.floor(box.maxY);
            int minZ = (int) Math.floor(box.minZ);
            int maxZ = (int) Math.floor(box.maxZ);
            outer:
            for (int x = minX; x <= maxX; x++) {
                for (int y = minY; y <= maxY; y++) {
                    for (int z = minZ; z <= maxZ; z++) {
                        if (player.level().getFluidState(new net.minecraft.core.BlockPos(x, y, z)).is(FluidTags.WATER)) {
                            fluidWater = true;
                            break outer;
                        }
                    }
                }
            }
        }
        if (!fluidWater) {
            return false;
        }
        return player.isSprinting() || player.isSwimming();
    }

    /**
     * Horizontal distance moved since last position, in centimeters (floored, capped).
     */
    public static int horizontalCmSince(double lastX, double lastZ, double x, double z) {
        if (Double.isNaN(lastX) || Double.isNaN(lastZ)) {
            return 0;
        }
        double dx = x - lastX;
        double dz = z - lastZ;
        double blocks = Math.sqrt(dx * dx + dz * dz);
        if (blocks <= 0.0) {
            return 0;
        }
        int cm = (int) Math.floor(blocks * 100.0);
        return Math.min(MAX_CM_PER_TICK, cm);
    }
}
