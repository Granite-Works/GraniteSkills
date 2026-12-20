package dev.granite.graniteskills.fabric.menu;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

class FabricMenuLoreComponentWrapTest {

    @Test
    void wrapAdventureLines_preservesColorOnSecondLine() {
        String in = "<dark_gray>1111111111</dark_gray> <white>222222222222222222222222";
        List<Component> lines = FabricMenuLoreComponentWrap.wrapAdventureLines(in, 20);
        assertTrue(lines.size() >= 2, () -> "lines=" + lines);
        TextColor secondLineColor = lines.get(1).style().color();
        assertTrue(
                secondLineColor != null && secondLineColor.equals(NamedTextColor.WHITE),
                "second line should keep white style: " + secondLineColor);
    }
}
