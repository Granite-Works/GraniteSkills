package dev.granite.graniteskills.fabric;

import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FabricSoundNamesTest {

    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void bukkitEnumAndRegistryIdsResolveToTheSameSound() {
        for (String name : new String[] {"ENTITY_PLAYER_LEVELUP", "entity.player.levelup", "minecraft:entity.player.levelup"}) {
            assertEquals(SoundEvents.PLAYER_LEVELUP, FabricSoundNames.sound(name).orElseThrow().value(), name);
        }
        assertEquals("minecraft:block.note_block.pling",
                FabricSoundNames.sound("BLOCK_NOTE_BLOCK_PLING").orElseThrow().value().location().toString());
    }

    @Test
    void unknownNamesAreEmptySoTheCallerFallsBack() {
        assertTrue(FabricSoundNames.sound("NOT_A_SOUND").isEmpty());
        assertTrue(FabricSoundNames.sound("").isEmpty());
        assertTrue(FabricSoundNames.category("LOUD").isEmpty());
        assertEquals(Optional.of(SoundSource.MASTER), FabricSoundNames.category("master"));
        assertEquals(Optional.of(SoundSource.PLAYERS), FabricSoundNames.category("PLAYERS"));
    }
}
