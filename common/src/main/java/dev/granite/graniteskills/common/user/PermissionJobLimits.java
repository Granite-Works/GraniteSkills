package dev.granite.graniteskills.common.user;

import org.jetbrains.annotations.Nullable;

/**
 * Resolves {@code graniteskills.jobs.limit.<n>} grants to the highest limit, as Bukkit {@code BukkitUser#getPermissionJobLimit}.
 */
public final class PermissionJobLimits {

    private static final String PREFIX = "graniteskills.jobs.limit.";

    private PermissionJobLimits() {
    }

    /** @return the highest granted limit, or 0 when none is granted */
    public static int highest(@Nullable Iterable<String> permissions) {
        if (permissions == null) {
            return 0;
        }
        int highest = 0;
        for (String permission : permissions) {
            if (permission == null || !permission.startsWith(PREFIX)) {
                continue;
            }
            try {
                highest = Math.max(highest, Integer.parseInt(permission.substring(PREFIX.length())));
            } catch (NumberFormatException ignored) {
            }
        }
        return highest;
    }
}
