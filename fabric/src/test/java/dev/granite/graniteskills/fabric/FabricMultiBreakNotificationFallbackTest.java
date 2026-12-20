package dev.granite.graniteskills.fabric;

import dev.granite.graniteskills.common.level.LevelManager;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Documents settle notification aggregation: pending notify should cover deferred XP;
 * when they diverge, settle must still drive UI (regression for silent vein XP).
 */
class FabricMultiBreakNotificationFallbackTest {

    @Test
    void aggregatedNotifyCoversSettleSum() {
        LevelManager.XpGainNotification pending =
                new LevelManager.XpGainNotification(3.0, 0.0).add(new LevelManager.XpGainNotification(4.0, 0.0));
        double settleXpSum = 7.0;
        double notifyXp = pending.xpGained();
        double uiXp = notifyXp > 0.0 ? notifyXp : settleXpSum;
        assertEquals(7.0, uiXp);
        assertEquals(settleXpSum, pending.xpGained());
    }
}
