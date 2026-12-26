package dev.granite.graniteskills.fabric.loot;

import dev.granite.graniteskills.api.loot.Loot;
import dev.granite.graniteskills.api.loot.LootContext;
import dev.granite.graniteskills.api.loot.LootPool;
import dev.granite.graniteskills.api.loot.LootTable;
import dev.granite.graniteskills.api.registry.NamespacedId;
import dev.granite.graniteskills.api.skill.Skill;
import dev.granite.graniteskills.api.skill.Skills;
import dev.granite.graniteskills.api.source.SkillSource;
import dev.granite.graniteskills.api.source.type.DamageXpSource.DamageCause;
import dev.granite.graniteskills.api.source.type.EntityXpSource;
import dev.granite.graniteskills.api.source.type.EntityXpSource.EntityDamagers;
import dev.granite.graniteskills.api.source.type.EntityXpSource.EntityTriggers;
import dev.granite.graniteskills.common.commands.CommandExecutor;
import dev.granite.graniteskills.common.config.Option;
import dev.granite.graniteskills.common.loot.AbstractLootHandler;
import dev.granite.graniteskills.common.loot.CommandLoot;
import dev.granite.graniteskills.common.message.MessageKey;
import dev.granite.graniteskills.common.source.SourceTypes;
import dev.granite.graniteskills.common.user.User;
import dev.granite.graniteskills.common.util.data.Pair;
import dev.granite.graniteskills.common.util.text.TextUtil;
import dev.granite.graniteskills.fabric.FabricDamageCauseMapper;
import dev.granite.graniteskills.fabric.FabricGraniteSkills;
import dev.granite.graniteskills.fabric.FabricUser;
import dev.granite.graniteskills.fabric.FabricXpHandlerUtil;
import dev.granite.graniteskills.fabric.loot.context.FabricMobContext;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/** Fabric counterpart to Bukkit {@link dev.granite.graniteskills.bukkit.loot.handler.MobLootHandler}. */
public final class FabricMobLootHandler extends AbstractLootHandler {

    private final FabricGraniteSkills plugin;

    public FabricMobLootHandler(FabricGraniteSkills plugin) {
        this.plugin = plugin;
    }

    public static void register(FabricGraniteSkills plugin) {
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, damageSource) -> {
            if (!(entity.level() instanceof ServerLevel level) || level.isClientSide()) {
                return;
            }
            if (entity instanceof ServerPlayer) {
                return;
            }
            Pair<ServerPlayer, EntityDamagers> damagerPair = resolveDamager(damageSource);
            if (damagerPair == null) {
                return;
            }
            ServerPlayer player = damagerPair.first();
            EntityDamagers damager = damagerPair.second();
            FabricMobLootHandler handler = new FabricMobLootHandler(plugin);
            if (handler.failsChecks(player, true)) {
                return;
            }
            User user = plugin.getUserManager().getUser(player.getUUID());
            if (user == null) {
                return;
            }
            LootTable table = plugin.getFabricLootManager().getLootTable(NamespacedId.fromDefault("mob"));
            if (table == null || !table.checkRequirements(user.getUuid())) {
                return;
            }
            DamageCause damageCause = FabricDamageCauseMapper.toApiCause(damageSource);
            SkillSource<EntityXpSource> skillSource = handler.resolveSkillSource(entity, damager, damageCause, EntityTriggers.DEATH);
            if (skillSource == null) {
                skillSource = handler.resolveSkillSource(entity, damager, damageCause, EntityTriggers.DAMAGE);
            }
            Skill skill = Skills.FIGHTING;
            if (skillSource != null) {
                skill = skillSource.skill();
            }

            FabricMobContext mobContext = new FabricMobContext(entity.getType());

            for (LootPool pool : table.getPools()) {
                if (handler.isMobPoolUnobtainable(pool, entity.getType())) {
                    continue;
                }
                if (!pool.checkRequirements(user.getUuid())) {
                    continue;
                }
                double chance = handler.getCommonChance(pool, user);
                if (ThreadLocalRandom.current().nextDouble() >= chance) {
                    continue;
                }
                Loot selected = handler.selectMobLoot(pool, mobContext, user);
                if (selected instanceof FabricItemLoot itemLoot) {
                    handler.giveMobItemLoot(player, level, entity, itemLoot, skill, table);
                    break;
                } else if (selected instanceof CommandLoot commandLoot) {
                    handler.giveCommandLoot(player, commandLoot, skill);
                    break;
                } else if (selected == null) {
                    break;
                }
            }
        });
    }

    private boolean isMobPoolUnobtainable(LootPool pool, net.minecraft.world.entity.EntityType<?> entityType) {
        for (Loot loot : pool.getLoot()) {
            Set<LootContext> contexts = loot.getValues().getContexts().getOrDefault("mobs", Set.of());
            if (contexts.isEmpty()) {
                return false;
            }
            for (LootContext context : contexts) {
                if (context instanceof FabricMobContext mob && mob.entityType().equals(entityType)) {
                    return false;
                }
            }
        }
        return true;
    }

    private Loot selectMobLoot(LootPool pool, FabricMobContext providedContext, User user) {
        UUID uuid = user.getUuid();
        net.minecraft.world.entity.EntityType<?> providedType = providedContext.entityType();
        return pool.rollLoot(loot -> {
            if (!loot.checkRequirements(uuid)) {
                return false;
            }
            Set<LootContext> lootContexts = loot.getValues().getContexts().get("mobs");
            if (lootContexts != null && providedType != null) {
                boolean matched = false;
                for (LootContext context : lootContexts) {
                    if (context instanceof FabricMobContext mob && mob.entityType().equals(providedType)) {
                        matched = true;
                        break;
                    }
                }
                return matched;
            }
            return true;
        }).orElse(null);
    }

    private void giveMobItemLoot(ServerPlayer player, ServerLevel level, LivingEntity entity, FabricItemLoot loot,
            Skill skill, LootTable table) {
        ItemStack drop = FabricLootItemSupplier.supplyItem(plugin, table, loot.getItem());
        drop = FabricLootItemDamage.applyDamage(drop, loot.getMinDamage(), loot.getMaxDamage());
        if (drop == null || drop.isEmpty()) {
            return;
        }
        drop.setCount(FabricSkillLoot.rollAmount(loot.getMinAmount(), loot.getMaxAmount()));
        boolean toInventory = plugin.getFabricLootManager().toInventory(player.getMainHandItem());
        User user = plugin.getUserManager().getUser(player.getUUID());
        FabricLootDropHook.deliver(plugin, player, level, entity.blockPosition(), user, drop,
                FabricLootDropCause.MOB_LOOT_TABLE, toInventory);
        attemptSendMessage(player, loot);
        giveLootXp(player, loot, null, skill);
    }

    private void giveCommandLoot(ServerPlayer player, CommandLoot loot, Skill skill) {
        User user = plugin.getUserManager().getUser(player.getUUID());
        String name = player.getName().getString();
        for (String command : loot.getCommands()) {
            String resolved = TextUtil.replace(command, "{player}", name);
            if (loot.getExecutor() == CommandExecutor.CONSOLE || user == null) {
                plugin.runConsoleCommand(resolved);
            } else {
                plugin.runPlayerCommand(user, resolved);
            }
        }
        attemptSendMessage(player, loot);
        giveLootXp(player, loot, null, skill);
    }

    private void attemptSendMessage(ServerPlayer player, Loot loot) {
        String message = loot.getValues().getMessage();
        if (message == null || message.isEmpty()) {
            return;
        }
        User user = plugin.getUserManager().getUser(player.getUUID());
        Locale locale = user.getLocale();
        MessageKey messageKey = MessageKey.of(message);
        String resolved = plugin.getMsg(messageKey, locale);
        if (resolved != null) {
            message = resolved;
        }
        user.sendMessage(message);
    }

    private void giveLootXp(ServerPlayer player, Loot loot, @Nullable dev.granite.graniteskills.api.source.XpSource source,
            Skill skill) {
        if (FabricXpHandlerUtil.shouldBlockXp(plugin, player, skill, SourceTypes.ENTITY)) {
            return;
        }
        User user = plugin.getUserManager().getUser(player.getUUID());
        Object xpObj = loot.getValues().getOptions().get("xp");
        double xp;
        if (xpObj instanceof Integer i) {
            xp = i;
        } else if (xpObj instanceof Double d) {
            xp = d;
        } else {
            xp = -1.0;
        }
        if (xp < 0 && source != null) {
            plugin.getLevelManager().addXp(user, skill, source, source.getXp());
        } else if (xp > 0) {
            plugin.getLevelManager().addXp(user, skill, source, xp);
        }
    }

    private boolean failsChecks(ServerPlayer player, boolean disableInCreative) {
        if (disableInCreative && plugin.configBoolean(Option.DISABLE_IN_CREATIVE_MODE)
                && player.getAbilities().instabuild) {
            return true;
        }
        String worldName = FabricUser.worldNameCompat(player);
        return plugin.getWorldManager().isBlockedWorld(worldName) || plugin.getWorldManager().isDisabledWorld(worldName);
    }

    @Nullable
    private SkillSource<EntityXpSource> resolveSkillSource(LivingEntity entity, EntityDamagers damager,
            DamageCause damageCause, EntityTriggers preferred) {
        String entityPath = BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).getPath();
        for (SkillSource<EntityXpSource> entry : plugin.getSkillManager().getSourcesOfType(EntityXpSource.class)) {
            EntityXpSource source = entry.source();
            if (!Arrays.asList(source.getTriggers()).contains(preferred)) {
                continue;
            }
            String configured = plugin.getPlatformUtil().convertEntityName(source.getEntity().toLowerCase(Locale.ROOT));
            if (!entityPath.equalsIgnoreCase(configured)) {
                continue;
            }
            if (source.getDamagers() == null || !Arrays.asList(source.getDamagers()).contains(damager)) {
                continue;
            }
            return entry;
        }
        return null;
    }

    @Nullable
    private static Pair<ServerPlayer, EntityDamagers> resolveDamager(DamageSource source) {
        if (source.getDirectEntity() instanceof ServerPlayer player) {
            return new Pair<>(player, EntityDamagers.PLAYER);
        }
        if (source.getDirectEntity() instanceof Projectile projectile
                && projectile.getOwner() instanceof ServerPlayer shooter) {
            return new Pair<>(shooter, EntityDamagers.PROJECTILE);
        }
        return null;
    }
}
