package dev.granite.graniteskills.fabric;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;

import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Resolves config sound names the way Bukkit {@code SoundUtil.getFromEitherName} does: a registry id
 * ({@code entity.player.levelup}, {@code minecraft:entity.player.levelup}) or a Bukkit enum name
 * ({@code ENTITY_PLAYER_LEVELUP}).
 */
public final class FabricSoundNames {

    private static final Map<String, Optional<Holder<SoundEvent>>> CACHE = new ConcurrentHashMap<>();

    private FabricSoundNames() {
    }

    public static Optional<Holder<SoundEvent>> sound(String name) {
        if (name == null || name.isBlank()) {
            return Optional.empty();
        }
        return CACHE.computeIfAbsent(name.trim(), FabricSoundNames::lookup);
    }

    /** Bukkit {@code SoundCategory} names match {@link SoundSource} constants. */
    public static Optional<SoundSource> category(String name) {
        if (name == null || name.isBlank()) {
            return Optional.empty();
        }
        try {
            return Optional.of(SoundSource.valueOf(name.trim().toUpperCase(Locale.ROOT)));
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    private static Optional<Holder<SoundEvent>> lookup(String name) {
        Identifier id = Identifier.tryParse(name.toLowerCase(Locale.ROOT));
        if (id != null) {
            Optional<SoundEvent> direct = BuiltInRegistries.SOUND_EVENT.getOptional(id);
            if (direct.isPresent()) {
                return Optional.of(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(direct.get()));
            }
        }
        String enumName = name.toUpperCase(Locale.ROOT);
        for (Identifier key : BuiltInRegistries.SOUND_EVENT.keySet()) {
            if (key.getPath().replace('.', '_').toUpperCase(Locale.ROOT).equals(enumName)) {
                return BuiltInRegistries.SOUND_EVENT.getOptional(key).map(BuiltInRegistries.SOUND_EVENT::wrapAsHolder);
            }
        }
        return Optional.empty();
    }
}
