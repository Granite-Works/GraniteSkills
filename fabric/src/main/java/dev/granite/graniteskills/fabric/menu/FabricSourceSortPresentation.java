package dev.granite.graniteskills.fabric.menu;

import dev.granite.graniteskills.common.message.type.MenuMessage;
import dev.granite.graniteskills.fabric.FabricGraniteSkills;
import dev.granite.graniteskills.fabric.command.FabricSourceSortType;
import dev.granite.graniteskills.fabric.text.FabricGraniteText;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Paper {@code SourcesMenu#getSortedTypesLore} parity for the sorter item. */
public final class FabricSourceSortPresentation {

    private FabricSourceSortPresentation() {}

    public static List<Component> sortTypeLoreLines(
            FabricGraniteSkills plugin, FabricSourceSortType selected, Locale locale) {
        List<Component> lines = new ArrayList<>();
        lines.add(FabricGraniteText.key("graniteskills.granite.menu.sources_sort_lore"));
        lines.add(Component.empty());
        for (FabricSourceSortType type : FabricSourceSortType.values()) {
            String typeName = plugin.getMsg(MenuMessage.valueOf(type.name()), locale);
            Component line =
                    type == selected
                            ? FabricGraniteText.key(
                                    "graniteskills.granite.menu.sources_sort_entry_selected", typeName)
                            : FabricGraniteText.key(
                                    "graniteskills.granite.menu.sources_sort_entry", typeName);
            lines.add(line);
        }
        lines.add(Component.empty());
        lines.add(FabricGraniteText.key("graniteskills.granite.menu.sources_sort_click"));
        return lines;
    }

    public static void applySortItemLore(
            ItemStack stack, FabricGraniteSkills plugin, FabricSourceSortType selected, Locale locale) {
        if (stack == null || stack.isEmpty()) {
            return;
        }
        List<Component> lore = new ArrayList<>(sortTypeLoreLines(plugin, selected, locale));
        stack.set(DataComponents.LORE, new ItemLore(lore));
    }
}
