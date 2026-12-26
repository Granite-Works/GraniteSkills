package dev.granite.graniteskills.fabric.menu;

import org.junit.jupiter.api.Test;
import org.spongepowered.configurate.ConfigurationNode;
import org.spongepowered.configurate.yaml.YamlConfigurationLoader;

import java.io.InputStream;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Stats hub lore uses {@code stats.<id>.desc} from messages (not hard-coded English in
 * {@link FabricMenuPresentation}).
 */
class FabricSprint114HubCopyContractTest {

    @Test
    void messagesEnDefinesStatDescriptionsForLockedHubStats() throws Exception {
        try (InputStream in =
                getClass()
                        .getClassLoader()
                        .getResourceAsStream("messages/messages_en.yml")) {
            assertTrue(in != null, "messages_en.yml on classpath");
            ConfigurationNode root =
                    YamlConfigurationLoader.builder().buildAndLoadString(new String(in.readAllBytes()));
            for (String id : FabricStatsTemplateSupport.LOCKED_STAT_IDS) {
                String desc = root.node("stats", id, "desc").getString("");
                assertFalse(desc.isBlank(), "missing stats." + id + ".desc in messages_en.yml");
            }
        }
    }
}
