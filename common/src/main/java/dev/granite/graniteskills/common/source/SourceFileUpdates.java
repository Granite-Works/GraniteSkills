package dev.granite.graniteskills.common.source;

import dev.granite.graniteskills.api.skill.Skill;
import dev.granite.graniteskills.api.skill.Skills;
import dev.granite.graniteskills.common.util.file.ConfigUpdate;
import org.spongepowered.configurate.ConfigurationNode;
import org.spongepowered.configurate.serialize.SerializationException;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class SourceFileUpdates {

    public final Map<Skill, Map<Integer, ConfigUpdate>> fileUpdates = new ConcurrentHashMap<>();

    public SourceFileUpdates() {
        define(Skills.FORAGING, 1, this::replaceTrunkAndLeafWithMaxBlocks);
        define(Skills.FORGING, 1, this::dropLegacyAnvilCombineSources);
        define(Skills.ENCHANTING, 1, this::dropLegacyAnvilCombineSources);
        define(Skills.ENCHANTING, 2, this::removeEnchantingGrindstoneSources);
        define(Skills.FORGING, 2, this::dropLegacyAnvilCombineSources);
    }

    public Map<Skill, Map<Integer, ConfigUpdate>> getFileUpdates() {
        return fileUpdates;
    }

    private void define(Skill skill, int fileVersion, ConfigUpdate update) {
        fileUpdates.computeIfAbsent(skill, k -> new ConcurrentHashMap<>()).put(fileVersion, update);
    }

    private void removeEnchantingGrindstoneSources(ConfigurationNode embedded, ConfigurationNode user) {
        for (String key : new String[]{"grindstone_per_level", "grindstone", "grindstone_levels", "grindstone_level"}) {
            user.node("sources").removeChild(key);
        }
    }

    private void dropLegacyAnvilCombineSources(ConfigurationNode embedded, ConfigurationNode user) {
        for (String legacy : SourceLegacyAnvilIds.LEGACY_TO_CANONICAL.keySet()) {
            String canonical = SourceLegacyAnvilIds.LEGACY_TO_CANONICAL.get(legacy);
            if (!user.node("sources", canonical).empty()) {
                user.node("sources").removeChild(legacy);
            }
        }
    }

    private void replaceTrunkAndLeafWithMaxBlocks(ConfigurationNode embedded, ConfigurationNode user) throws SerializationException {
        // Remove trunk and leaf keys
        for (ConfigurationNode sourceNode : user.node("sources").childrenMap().values()) {
            sourceNode.removeChild("trunk");
            sourceNode.removeChild("leaf");
        }

        // Set max blocks
        for (ConfigurationNode embeddedSource : embedded.node("sources").childrenMap().values()) {
            Object key = embeddedSource.key();
            if (key == null) continue;

            if (!embeddedSource.node("max_blocks").empty()) {
                ConfigurationNode userSource = user.node("sources", key);
                if (!userSource.empty() && userSource.node("max_blocks").empty()) {
                    userSource.node("max_blocks").set(embeddedSource.node("max_blocks"));
                }
            }
        }
    }

}
