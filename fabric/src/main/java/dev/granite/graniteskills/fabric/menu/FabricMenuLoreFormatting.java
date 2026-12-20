package dev.granite.graniteskills.fabric.menu;

import dev.granite.graniteskills.fabric.FabricGraniteSkills;
import dev.granite.graniteskills.fabric.text.FabricTextAdapter;
import dev.granite.graniteskills.fabric.text.FabricTextFormatter;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Player-facing menu lore: MiniMessage/legacy via {@link FabricTextFormatter} / {@link FabricTextAdapter}.
 */
public final class FabricMenuLoreFormatting {

    /** Owner rule (Sprint 121D): description/body lore wraps at this width. */
    public static final int DEFAULT_MENU_LORE_WRAP_WIDTH = 42;

    private FabricMenuLoreFormatting() {}

    /**
     * Word-wrap plain text at {@code maxLen}. Preserves explicit newlines (paragraphs). If input looks like
     * MiniMessage ({@code <...>}), returns one chunk. Overlong single words are hard-split.
     */
    public static List<String> wordWrapPlain(String input, int maxLen) {
        List<String> out = new ArrayList<>();
        if (input == null || input.isEmpty() || maxLen < 1) {
            return out;
        }
        if (input.contains("<") && input.contains(">")) {
            return wordWrapMiniMessage(input, maxLen);
        }
        String[] words = input.split("\\s+");
        StringBuilder line = new StringBuilder();
        for (String w : words) {
            if (w.isEmpty()) {
                continue;
            }
            if (w.length() > maxLen) {
                if (!line.isEmpty()) {
                    out.add(line.toString());
                    line = new StringBuilder();
                }
                for (int i = 0; i < w.length(); i += maxLen) {
                    out.add(w.substring(i, Math.min(i + maxLen, w.length())));
                }
                continue;
            }
            if (line.isEmpty()) {
                line.append(w);
            } else if (line.length() + 1 + w.length() <= maxLen) {
                line.append(' ').append(w);
            } else {
                out.add(line.toString());
                line = new StringBuilder(w);
            }
        }
        if (!line.isEmpty()) {
            out.add(line.toString());
        }
        return out;
    }

    /**
     * Wraps text that may contain MiniMessage tags. Visible width ignores {@code <tag>} segments; tags stay attached
     * to the words they prefix when a line breaks.
     */
    static List<String> wordWrapMiniMessage(String input, int maxLen) {
        List<String> out = new ArrayList<>();
        if (input == null || input.isEmpty() || maxLen < 1) {
            return out;
        }
        int i = 0;
        StringBuilder line = new StringBuilder();
        int visible = 0;
        while (i < input.length()) {
            if (input.charAt(i) == '<') {
                int close = input.indexOf('>', i);
                if (close > i) {
                    line.append(input, i, close + 1);
                    i = close + 1;
                    continue;
                }
            }
            while (i < input.length() && Character.isWhitespace(input.charAt(i))) {
                i++;
            }
            if (i >= input.length()) {
                break;
            }
            int wordStart = i;
            if (input.charAt(i) == '<') {
                int close = input.indexOf('>', i);
                if (close > i) {
                    i = close + 1;
                }
            }
            while (i < input.length()) {
                if (input.charAt(i) == '<') {
                    int close = input.indexOf('>', i);
                    if (close > i) {
                        i = close + 1;
                        continue;
                    }
                }
                if (Character.isWhitespace(input.charAt(i))) {
                    break;
                }
                i++;
            }
            String word = input.substring(wordStart, i);
            int wordVisible = visibleLengthIgnoringMiniMessageTags(word);
            if (wordVisible > maxLen) {
                if (!line.isEmpty()) {
                    out.add(line.toString());
                    line = new StringBuilder();
                    visible = 0;
                }
                out.add(word);
                continue;
            }
            int extra = line.isEmpty() ? wordVisible : 1 + wordVisible;
            if (visible + extra > maxLen) {
                out.add(line.toString());
                line = new StringBuilder(word);
                visible = wordVisible;
            } else {
                if (!line.isEmpty()) {
                    line.append(' ');
                    visible++;
                }
                line.append(word);
                visible += wordVisible;
            }
        }
        if (!line.isEmpty()) {
            out.add(line.toString());
        }
        return out;
    }

    private static int visibleLengthIgnoringMiniMessageTags(String text) {
        int len = 0;
        int i = 0;
        while (i < text.length()) {
            if (text.charAt(i) == '<') {
                int close = text.indexOf('>', i);
                if (close > i) {
                    i = close + 1;
                    continue;
                }
            }
            len++;
            i++;
        }
        return len;
    }

    public static Component formatMenuLine(FabricGraniteSkills plugin, String rawLine) {
        if (rawLine == null || rawLine.isEmpty()) {
            return Component.empty();
        }
        return FabricTextAdapter.toNativeText(FabricTextFormatter.toComponent(rawLine), plugin.getServer());
    }

    public static void appendWrappedFormattedLore(
            FabricGraniteSkills plugin,
            List<Component> lore,
            String multilineInput,
            int maxLines,
            int capSoft) {
        appendWrappedFormattedLore(
                plugin, lore, multilineInput, maxLines, DEFAULT_MENU_LORE_WRAP_WIDTH, capSoft);
    }

    public static void appendWrappedFormattedLore(
            FabricGraniteSkills plugin,
            List<Component> lore,
            String multilineInput,
            int maxLines,
            int maxCharsPerLine,
            int capSoft) {
        if (multilineInput == null || multilineInput.isEmpty()) {
            return;
        }
        String work = multilineInput;
        if (capSoft > 0 && work.length() > capSoft) {
            work = work.substring(0, capSoft) + "\u2026";
        }
        if (multilineInput.contains("<") && multilineInput.contains(">")) {
            lore.addAll(FabricMenuLoreComponentWrap.wrapToNativeLines(plugin, work, maxCharsPerLine, maxLines, -1));
            return;
        }
        String[] paragraphs = work.split("\n");
        for (String para : paragraphs) {
            String p = para.trim();
            if (p.isEmpty()) {
                continue;
            }
            List<String> chunks = wordWrapPlain(p, maxCharsPerLine);
            for (String chunk : chunks) {
                if (lore.size() >= maxLines) {
                    return;
                }
                lore.add(formatMenuLine(plugin, chunk));
            }
        }
    }
}
