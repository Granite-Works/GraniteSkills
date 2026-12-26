package dev.granite.graniteskills.fabric;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class ProjectileKillCreditTest {

    @Test
    void projectileXpGoesToTheShooterNotAnotherPlayer() {
        UUID shooter = UUID.randomUUID();
        UUID other = UUID.randomUUID();

        ProjectileKillCredit.Credit credit = ProjectileKillCredit.resolve(true, false, false, shooter, other, null);
        assertEquals(shooter, credit.playerId());
        assertNotEquals(other, credit.playerId());
        assertEquals(dev.granite.graniteskills.api.source.type.EntityXpSource.EntityDamagers.PROJECTILE, credit.damager());

        assertNull(ProjectileKillCredit.resolve(true, false, false, null, null, other));

        ProjectileKillCredit.Credit melee = ProjectileKillCredit.resolve(false, false, false, null, other, shooter);
        assertEquals(shooter, melee.playerId());
        assertNotEquals(other, melee.playerId());
    }

    @Test
    void thrownPotionDamagerHonorsAlchemyConfigFlag() {
        UUID shooter = UUID.randomUUID();
        var projectile = dev.granite.graniteskills.api.source.type.EntityXpSource.EntityDamagers.PROJECTILE;
        var thrown = dev.granite.graniteskills.api.source.type.EntityXpSource.EntityDamagers.THROWN_POTION;
        assertEquals(thrown, ProjectileKillCredit.resolve(true, true, true, shooter, null, null).damager());
        assertEquals(projectile, ProjectileKillCredit.resolve(true, true, false, shooter, null, null).damager());
    }
}
