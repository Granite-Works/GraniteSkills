package dev.granite.graniteskills.common.source;

import dev.granite.graniteskills.api.skill.Skills;
import dev.granite.graniteskills.common.util.file.FileUtil;
import org.junit.jupiter.api.Test;
import org.spongepowered.configurate.BasicConfigurationNode;
import org.spongepowered.configurate.ConfigurationNode;

import java.io.IOException;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GrindstoneSourceMigrationTest {

    @Test
    void embeddedForgingHasSingleGrindstoneCanonical() throws IOException {
        ConfigurationNode forging = loadEmbedded("sources/forging.yml");
        Set<String> keys = forging.node("sources").childrenMap().keySet().stream()
                .map(Object::toString)
                .collect(Collectors.toSet());
        assertTrue(keys.contains("grindstone_per_level"));
        assertFalse(keys.contains("grindstone"));
        assertFalse(keys.contains("grindstone_levels"));
    }

    @Test
    void embeddedEnchantingHasNoGrindstoneAfterV2() throws IOException {
        ConfigurationNode enchanting = loadEmbedded("sources/enchanting.yml");
        assertTrue(enchanting.node("file_version").getInt() >= 2);
        for (Object key : enchanting.node("sources").childrenMap().keySet()) {
            String name = key.toString();
            ConfigurationNode n = enchanting.node("sources", name);
            String type = n.node("type").getString("");
            assertFalse("grindstone".equalsIgnoreCase(type),
                    "enchanting must not register grindstone after v2: " + name);
        }
    }

    @Test
    void legacyAliasesSupersededWhenCanonicalInMergedKeys() {
        Set<String> merged = new HashSet<>();
        merged.add("grindstone_per_level");
        merged.add("grindstone");
        merged.add("grindstone_levels");
        assertTrue(SourceLegacyAnvilIds.isSupersededLegacy("grindstone", merged));
        assertTrue(SourceLegacyAnvilIds.isSupersededLegacy("grindstone_levels", merged));
        assertFalse(SourceLegacyAnvilIds.isSupersededLegacy("grindstone_per_level", merged));
    }

    @Test
    void enchantingV2MigrationRemovesGrindstoneCopies() throws IOException, org.spongepowered.configurate.serialize.SerializationException {
        ConfigurationNode embedded = loadEmbedded("sources/enchanting.yml");
        ConfigurationNode user = BasicConfigurationNode.root();
        user.node("file_version").set(1);
        user.node("sources").node("grindstone_per_level").set(embedded.node("sources", "combine_books_per_level"));
        user.node("sources").node("grindstone").set(embedded.node("sources", "combine_books_per_level"));
        user.node("sources").node("grindstone_levels").set(embedded.node("sources", "combine_books_per_level"));
        SourceFileUpdates updates = new SourceFileUpdates();
        updates.getFileUpdates().get(Skills.ENCHANTING).get(2).apply(embedded, user);
        assertTrue(user.node("sources", "grindstone_per_level").empty());
        assertTrue(user.node("sources", "grindstone").empty());
        assertTrue(user.node("sources", "grindstone_levels").empty());
    }

    private static ConfigurationNode loadEmbedded(String path) throws IOException {
        return FileUtil.loadEmbeddedYamlFile(path, GrindstoneSourceMigrationTest.class.getClassLoader(), true);
    }
}
