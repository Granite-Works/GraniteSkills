package dev.granite.graniteskills.fabric.ui;

/** Marks Granite-owned sidebar scoreboard packets for display-slot tracking. */
public final class FabricSidebarPacketContext {

    private static final ThreadLocal<Integer> DEPTH = ThreadLocal.withInitial(() -> 0);

    private FabricSidebarPacketContext() {
    }

    public static void runGraniteOwned(Runnable send) {
        DEPTH.set(DEPTH.get() + 1);
        try {
            send.run();
        } finally {
            int next = DEPTH.get() - 1;
            if (next <= 0) {
                DEPTH.remove();
            } else {
                DEPTH.set(next);
            }
        }
    }

    public static boolean isGraniteOwned() {
        return DEPTH.get() > 0;
    }
}
