package dev.granite.graniteskills.fabric.loot;

import dev.granite.graniteskills.api.loot.LootContext;
import dev.granite.graniteskills.fabric.loot.context.FabricMobContext;
import dev.granite.graniteskills.fabric.loot.context.FabricMobContextProvider;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.spongepowered.configurate.BasicConfigurationNode;
import org.spongepowered.configurate.yaml.YamlConfigurationLoader;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FabricMobContextProviderTest {

    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void parsesBukkitStyleMobNames() throws Exception {
        String yaml = "mobs:\n  - ZOMBIE\n  - skeleton\n";
        var node = YamlConfigurationLoader.builder().buildAndLoadString(yaml);
        FabricMobContextProvider provider = new FabricMobContextProvider();
        Set<LootContext> contexts = provider.parseContext(node);
        assertEquals(2, contexts.size());
        assertTrue(contexts.stream().anyMatch(c -> c instanceof FabricMobContext m && "zombie".equals(m.getName())));
        assertTrue(contexts.stream().anyMatch(c -> c instanceof FabricMobContext m && "skeleton".equals(m.getName())));
    }

    @Test
    void emptyMobsNodeYieldsEmptySet() throws Exception {
        BasicConfigurationNode node = BasicConfigurationNode.root();
        FabricMobContextProvider provider = new FabricMobContextProvider();
        Set<LootContext> contexts = provider.parseContext(node);
        assertTrue(contexts.isEmpty());
    }
}
