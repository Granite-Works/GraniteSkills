package dev.granite.graniteskills.common.ui;

import dev.granite.graniteskills.api.mana.ManaAbilities;
import dev.granite.graniteskills.common.mana.ManaAbilityData;
import dev.granite.graniteskills.common.mana.ManaAbilityLifecycle;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class SidebarManaAbilityPhaseTest {

    @Test
    void readiedActiveCooldownPriority() {
        ManaAbilityData data = new ManaAbilityData(ManaAbilities.SPEED_MINE);
        ManaAbilityLifecycle.markReady(data);
        assertEquals(SidebarManaAbilityRows.Phase.READIED, SidebarManaAbilityRows.phase(data));
        data.beginActive(40);
        assertEquals(SidebarManaAbilityRows.Phase.ACTIVE, SidebarManaAbilityRows.phase(data));
        data.endActive();
        data.setCooldown(60);
        assertEquals(SidebarManaAbilityRows.Phase.COOLDOWN, SidebarManaAbilityRows.phase(data));
        data.setCooldown(0);
        assertNull(SidebarManaAbilityRows.phase(data));
    }
}
