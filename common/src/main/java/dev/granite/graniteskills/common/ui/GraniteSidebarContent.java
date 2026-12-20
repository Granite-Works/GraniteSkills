package dev.granite.graniteskills.common.ui;

import java.util.List;

/** Scoreboard sidebar payload (title + stat lines + optional spacer/ability rows). */
public record GraniteSidebarContent(
        String title,
        String hpLine,
        String manaLine,
        List<String> extraLines) {

    public GraniteSidebarContent {
        extraLines = List.copyOf(extraLines);
    }
}
