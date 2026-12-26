package dev.granite.graniteskills.fabric;

import dev.granite.graniteskills.api.skill.Skill;
import dev.granite.graniteskills.common.config.Option;
import dev.granite.graniteskills.common.level.LevelManager;
import dev.granite.graniteskills.common.user.User;
import dev.granite.graniteskills.fabric.requirement.FabricRequirementHandlers;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import org.jetbrains.annotations.NotNull;

import java.util.Optional;

public final class FabricLevelManager extends LevelManager {

    private final FabricGraniteSkills plugin;

    public FabricLevelManager(FabricGraniteSkills plugin) {
        super(plugin);
        this.plugin = plugin;
    }

    public void loadXpRequirements() {
        new FabricXpRequirementsLoader(plugin, xpRequirements).load();
    }

    /**
     * Registers event-based XP handlers. Fishing uses {@link dev.granite.graniteskills.fabric.mixin.FishingBobberEntityMixin}
     * (no explicit register call).
     */
    public void registerFabricXpHandlers() {
        FabricRequirementHandlers.register(plugin);
        FabricBrewingOwnerTracker.register();
        FabricBlockBreakHandler.register(plugin);
        FabricBlockInteractHandler.register(plugin);
        FabricEntityKillHandler.register(plugin);
        dev.granite.graniteskills.fabric.loot.FabricMobLootHandler.register(plugin);
        FabricCombatXpHandler.register(plugin);
        FabricStatisticXpHandler.start(plugin);
        FabricSwimmingStatisticCredit.register(plugin);
        FabricJumpingXpHandler.register(plugin);
    }

    @Override
    public void sendXpGainNotification(User user, Skill skill, double xpGained, double income) {
        super.sendXpGainNotification(user, skill, xpGained, income);
    }

    @Override
    public void playLevelUpSound(@NotNull User user) {
        ServerPlayer player = FabricUser.getPlayer(user);
        if (player == null) {
            return;
        }
        String type = plugin.configString(Option.LEVELER_SOUND_TYPE);
        String category = plugin.configString(Option.LEVELER_SOUND_CATEGORY);
        Optional<Holder<SoundEvent>> sound = FabricSoundNames.sound(type);
        Optional<SoundSource> source = FabricSoundNames.category(category);
        if (sound.isPresent() && source.isPresent()) {
            playTo(player, sound.get(), source.get(),
                    (float) plugin.configDouble(Option.LEVELER_SOUND_VOLUME),
                    (float) plugin.configDouble(Option.LEVELER_SOUND_PITCH));
            return;
        }
        plugin.logger().warn("Error playing level up sound: " + (sound.isPresent() ? category : type)
                + ", played the default sound instead");
        playTo(player, BuiltInRegistries.SOUND_EVENT.wrapAsHolder(SoundEvents.PLAYER_LEVELUP), SoundSource.MASTER, 1f, 0.5f);
    }

    /** Only the leveling player hears it; {@code Player#playSound} broadcasts to everyone but them. */
    private static void playTo(ServerPlayer player, Holder<SoundEvent> sound, SoundSource source, float volume, float pitch) {
        player.connection.send(new ClientboundSoundPacket(sound, source, player.getX(), player.getY(), player.getZ(),
                volume, pitch, player.getRandom().nextLong()));
    }
}
