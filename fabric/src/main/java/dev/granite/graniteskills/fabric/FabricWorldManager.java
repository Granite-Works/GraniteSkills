package dev.granite.graniteskills.fabric;

import com.google.common.collect.Sets;
import dev.granite.graniteskills.common.GraniteSkillsPlugin;
import dev.granite.graniteskills.common.config.ConfigurateLoader;
import dev.granite.graniteskills.common.region.WorldManager;
import org.spongepowered.configurate.ConfigurationNode;
import org.spongepowered.configurate.serialize.TypeSerializerCollection;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Set;

public final class FabricWorldManager implements WorldManager {

    private final GraniteSkillsPlugin plugin;
    private Set<String> blockedWorlds = Set.of();
    private Set<String> disabledWorlds = Set.of();
    private Set<String> checkReplaceBlockedWorlds = Set.of();

    public FabricWorldManager(GraniteSkillsPlugin plugin) {
        this.plugin = plugin;
    }

    public void loadWorlds() {
        ConfigurateLoader loader = new ConfigurateLoader(plugin, TypeSerializerCollection.builder().build());
        try {
            ConfigurationNode config = loader.loadUserFile("config.yml");
            blockedWorlds = Sets.newConcurrentHashSet();
            disabledWorlds = Sets.newConcurrentHashSet();
            int count = 0;
            for (String w : config.node("blocked_worlds").getList(String.class, new ArrayList<>())) {
                blockedWorlds.add(w);
                count++;
            }
            for (String w : config.node("disabled_worlds").getList(String.class, new ArrayList<>())) {
                disabledWorlds.add(w);
                count++;
            }
            Set<String> checkReplace = Sets.newConcurrentHashSet();
            for (String w : config.node("check_block_replace", "blocked_worlds").getList(String.class, new ArrayList<>())) {
                checkReplace.add(w);
                count++;
            }
            checkReplaceBlockedWorlds = checkReplace;
            plugin.logger().info("Loaded " + count + " blocked/disabled world entries (Fabric maps overworld to \"world\" and other dimensions by registry path).");
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @Override
    public boolean isBlockedWorld(String worldName) {
        return blockedWorlds.contains(worldName);
    }

    @Override
    public boolean isDisabledWorld(String worldName) {
        return disabledWorlds.contains(worldName);
    }

    /** Bukkit {@code isCheckReplaceDisabled}: placements in these worlds are not marked, so breaking them still pays XP. */
    public boolean isCheckReplaceDisabled(String worldName) {
        return checkReplaceBlockedWorlds.contains(worldName);
    }
}
