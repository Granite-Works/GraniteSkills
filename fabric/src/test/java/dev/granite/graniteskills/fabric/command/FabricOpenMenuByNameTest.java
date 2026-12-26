package dev.granite.graniteskills.fabric.command;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

class FabricOpenMenuByNameTest {

    @Test
    void builtInWhitelistMatchesMenuKeys() {
        assertTrue(FabricCommandBuiltInMenuId.OPENVIA_COMMAND.contains("skills"));
        assertTrue(FabricCommandBuiltInMenuId.resolveForOpenCommand("LEVEL_PROGRESSION").isPresent());
        assertTrue(FabricCommandBuiltInMenuId.resolveForOpenCommand("not-a-menu").isEmpty());
    }
}
