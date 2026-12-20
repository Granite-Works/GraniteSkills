package dev.granite.graniteskills.common.mana;

/**
 * Owner rule: computed reuse cooldown is {@code base + perLevel * (level - 1)}, floored at 0, capped at
 * {@link #MAX_SECONDS} without raising values already below the cap. Zero stays immediate reuse.
 */
public final class ManaReuseCooldown {

    /** Maximum mana ability reuse cooldown (seconds); does not affect mana regeneration. */
    public static final double MAX_SECONDS = 120.0;

    private ManaReuseCooldown() {}

    public static double effectiveSeconds(double baseCooldown, double cooldownPerLevel, int level) {
        if (level < 1) {
            level = 1;
        }
        double raw = baseCooldown + cooldownPerLevel * (level - 1);
        if (raw <= 0.0) {
            return 0.0;
        }
        return Math.min(MAX_SECONDS, raw);
    }
}
