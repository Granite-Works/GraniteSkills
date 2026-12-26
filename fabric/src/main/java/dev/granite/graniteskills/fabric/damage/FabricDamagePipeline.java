package dev.granite.graniteskills.fabric.damage;

import dev.granite.graniteskills.api.damage.DamageCalculator;
import dev.granite.graniteskills.api.damage.DamageType;
import dev.granite.graniteskills.api.source.type.DamageXpSource.DamageCause;
import dev.granite.graniteskills.fabric.FabricAbilityManager;
import dev.granite.graniteskills.fabric.FabricDamageCauseMapper;
import dev.granite.graniteskills.fabric.FabricGraniteSkills;
import dev.granite.graniteskills.fabric.FabricUser;
import dev.granite.graniteskills.fabric.ability.FabricAgilityAbilities;
import dev.granite.graniteskills.fabric.ability.FabricArcheryAbilities;
import dev.granite.graniteskills.fabric.ability.FabricEnduranceAbilities;
import dev.granite.graniteskills.fabric.ability.FabricHealingAbilities;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import org.jetbrains.annotations.Nullable;

/**
 * Ports Bukkit {@link dev.granite.graniteskills.bukkit.damage.DamageHandler} + {@link dev.granite.graniteskills.bukkit.listeners.CriticalHandler}
 * attack/defense trait stages for incoming {@link LivingEntity#hurtServer} calls.
 */
public final class FabricDamagePipeline {

    private FabricDamagePipeline() {
    }

    public static float modifyIncomingDamage(ServerLevel world, LivingEntity target, DamageSource source, float amount) {
        if (amount <= 0f) {
            return amount;
        }
        // Defense in depth if an injector ever runs before vanilla rejection.
        if (world != null && target.isInvulnerableTo(world, source)) {
            return amount;
        }
        if (target.isDeadOrDying()) {
            return amount;
        }
        FabricGraniteSkills plugin = FabricGraniteSkills.getInstance();
        if (plugin == null) {
            return amount;
        }

        ServerPlayer attackingPlayer = resolveAttackingPlayer(source);
        ServerPlayer targetPlayer = target instanceof ServerPlayer sp ? sp : null;

        if (attackingPlayer == null && targetPlayer == null) {
            return amount;
        }

        if (attackingPlayer != null) {
            if (FabricDamageCauseMapper.toApiCause(source) == DamageCause.THORNS) {
                return amount;
            }
            String w = FabricUser.worldNameCompat(attackingPlayer);
            if (plugin.getWorldManager().isDisabledWorld(w)) {
                return amount;
            }
        }
        if (targetPlayer != null) {
            String w = FabricUser.worldNameCompat(targetPlayer);
            if (plugin.getWorldManager().isDisabledWorld(w)) {
                return amount;
            }
        }

        // Mojmap: getEntity() is the responsible/causing entity (often the shooter);
        // getDirectEntity() is the projectile or other direct source used for weapon type.
        Entity causing = source.getEntity();
        Entity directAttacker = source.getDirectEntity() != null ? source.getDirectEntity() : causing;
        DamageType skillsType = FabricDamageTypeResolver.resolve(directAttacker, attackingPlayer);
        if (targetPlayer != null) {
            amount = FabricAgilityAbilities.adjustFall(plugin, targetPlayer, source, amount);
            amount *= FabricHealingAbilities.goldenHeartMultiplier(targetPlayer);
            if (attackingPlayer != null && FabricDamageCauseMapper.toApiCause(source) == DamageCause.ENTITY_ATTACK) {
                FabricEnduranceAbilities.onPlayerMelee(attackingPlayer, targetPlayer);
            }
        }

        FabricDamageMeta meta = new FabricDamageMeta(directAttacker, target, skillsType, source, amount, "vanilla");

        FabricAbilityManager abilities = (FabricAbilityManager) plugin.getAbilityManager();

        if (attackingPlayer != null) {
            FabricCriticalHandler.apply(plugin, meta, attackingPlayer);
            abilities.applyAbilityAttackDamage(meta, attackingPlayer);
            FabricAttackDamageApplier.apply(plugin, meta, attackingPlayer);
            if (skillsType == DamageType.BOW) {
                if (source.getDirectEntity() instanceof net.minecraft.world.entity.projectile.arrow.AbstractArrow arrow) {
                    FabricArcheryAbilities.applyPiercing(attackingPlayer, arrow, Double.NaN);
                }
                FabricArcheryAbilities.applyStun(attackingPlayer, target, Double.NaN);
            }
        }
        if (targetPlayer != null) {
            abilities.applyAbilityDefenseDamage(meta, targetPlayer);
            FabricDamageReductionApplier.apply(plugin, meta, targetPlayer);
        }

        double modified = DamageCalculator.computeModifiedDamage(
                meta.getBaseDamage(),
                meta.getAttackModifiers(),
                meta.getDefenseModifiers());

        if (Double.isNaN(modified) || Double.isInfinite(modified)) {
            return amount;
        }
        return Math.max(0f, (float) modified);
    }

    /**
     * Bukkit fighting {@code DamageEvent} only applies Parry when {@code getAttackerAsPlayer() != null}.
     */
    public static boolean hasAttackingPlayer(DamageSource source) {
        return resolveAttackingPlayer(source) != null;
    }

    private static @Nullable ServerPlayer resolveAttackingPlayer(DamageSource source) {
        Entity causing = source.getEntity();
        if (causing instanceof ServerPlayer sp) {
            return sp;
        }
        Entity direct = source.getDirectEntity();
        if (direct instanceof Projectile projectile) {
            Entity owner = projectile.getOwner();
            if (owner instanceof ServerPlayer sp) {
                return sp;
            }
        }
        if (causing instanceof Projectile projectile) {
            Entity owner = projectile.getOwner();
            if (owner instanceof ServerPlayer sp) {
                return sp;
            }
        }
        return null;
    }
}
