package dev.granite.graniteskills.fabric.menu;

import dev.granite.graniteskills.fabric.FabricGraniteSkills;
import dev.granite.graniteskills.fabric.text.FabricTextAdapter;
import dev.granite.graniteskills.fabric.text.FabricTextFormatter;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.Style;

import java.util.ArrayList;
import java.util.List;

/**
 * Wraps formatted ability lore as Adventure components so MiniMessage / legacy styles survive line breaks.
 */
public final class FabricMenuLoreComponentWrap {

    private FabricMenuLoreComponentWrap() {}

    private record StyledToken(String text, Style style) {}

    public static List<net.minecraft.network.chat.Component> wrapToNativeLines(
            FabricGraniteSkills plugin, String multilineInput, int maxCharsPerLine, int maxLines, int capSoft) {
        if (multilineInput == null || multilineInput.isBlank()) {
            return List.of();
        }
        String work = multilineInput;
        if (capSoft > 0 && work.length() > capSoft) {
            work = work.substring(0, capSoft) + "\u2026";
        }
        List<net.minecraft.network.chat.Component> out = new ArrayList<>();
        for (String para : work.split("\n")) {
            String p = para.trim();
            if (p.isEmpty()) {
                continue;
            }
            for (net.kyori.adventure.text.Component line : wrapAdventureLines(p, maxCharsPerLine)) {
                if (out.size() >= maxLines) {
                    return out;
                }
                out.add(FabricTextAdapter.toNativeText(line, plugin.getServer()));
            }
        }
        return out;
    }

    static List<net.kyori.adventure.text.Component> wrapAdventureLines(String input, int maxCharsPerLine) {
        net.kyori.adventure.text.Component root = FabricTextFormatter.toComponent(input);
        List<StyledToken> tokens = flattenWords(root);
        if (tokens.isEmpty()) {
            return List.of(root);
        }
        List<net.kyori.adventure.text.Component> lines = new ArrayList<>();
        List<StyledToken> lineTokens = new ArrayList<>();
        int lineVisible = 0;
        Style lastStyle = Style.empty();
        for (StyledToken token : tokens) {
            int tokenVisible = visibleLength(token.text());
            if (tokenVisible == 0) {
                lineTokens.add(token);
                continue;
            }
            if (tokenVisible > maxCharsPerLine) {
                flushLine(lines, lineTokens, lastStyle);
                lineTokens = new ArrayList<>();
                lineVisible = 0;
                for (int i = 0; i < token.text().length(); i += maxCharsPerLine) {
                    String chunk = token.text().substring(i, Math.min(i + maxCharsPerLine, token.text().length()));
                    lines.add(net.kyori.adventure.text.Component.text(chunk, token.style()));
                    lastStyle = token.style();
                }
                continue;
            }
            int extra = lineVisible == 0 ? tokenVisible : tokenVisible + (needsSpaceBefore(lineTokens, token) ? 1 : 0);
            if (lineVisible > 0 && lineVisible + extra > maxCharsPerLine) {
                lastStyle = lineStyleAtEnd(lineTokens, lastStyle);
                flushLine(lines, lineTokens, lastStyle);
                lineTokens = new ArrayList<>();
                lineVisible = 0;
            }
            lineTokens.add(token);
            lineVisible += extra;
        }
        if (!lineTokens.isEmpty()) {
            lastStyle = lineStyleAtEnd(lineTokens, lastStyle);
            flushLine(lines, lineTokens, lastStyle);
        }
        return lines.isEmpty() ? List.of(root) : lines;
    }

    private static boolean needsSpaceBefore(List<StyledToken> lineTokens, StyledToken next) {
        if (lineTokens.isEmpty() || next.text().isEmpty()) {
            return false;
        }
        char last = lastVisibleChar(lineTokens);
        char first = next.text().charAt(0);
        return !Character.isWhitespace(last) && !Character.isWhitespace(first);
    }

    private static char lastVisibleChar(List<StyledToken> lineTokens) {
        for (int i = lineTokens.size() - 1; i >= 0; i--) {
            String t = lineTokens.get(i).text();
            for (int j = t.length() - 1; j >= 0; j--) {
                if (!Character.isWhitespace(t.charAt(j))) {
                    return t.charAt(j);
                }
            }
        }
        return 0;
    }

    private static Style lineStyleAtEnd(List<StyledToken> lineTokens, Style fallback) {
        for (int i = lineTokens.size() - 1; i >= 0; i--) {
            StyledToken t = lineTokens.get(i);
            if (!t.text().isBlank()) {
                return t.style();
            }
        }
        return fallback;
    }

    private static void flushLine(
            List<net.kyori.adventure.text.Component> lines, List<StyledToken> lineTokens, Style carryIntoNext) {
        if (lineTokens.isEmpty()) {
            return;
        }
        net.kyori.adventure.text.Component built = net.kyori.adventure.text.Component.empty();
        boolean first = true;
        for (StyledToken token : lineTokens) {
            String text = token.text();
            if (text.isEmpty()) {
                continue;
            }
            if (!first && needsSpaceBetween(built, text)) {
                built = built.append(net.kyori.adventure.text.Component.space().style(token.style()));
            }
            built = built.append(net.kyori.adventure.text.Component.text(text, token.style()));
            first = false;
        }
        lines.add(built);
    }

    private static boolean needsSpaceBetween(net.kyori.adventure.text.Component built, String nextText) {
        if (nextText.isEmpty() || Character.isWhitespace(nextText.charAt(0))) {
            return false;
        }
        if (built instanceof TextComponent tc && !tc.content().isEmpty()) {
            return !Character.isWhitespace(tc.content().charAt(tc.content().length() - 1));
        }
        return true;
    }

    private static List<StyledToken> flattenWords(net.kyori.adventure.text.Component root) {
        List<StyledToken> out = new ArrayList<>();
        walkTokens(root, Style.empty(), out);
        return out;
    }

    private static void walkTokens(
            net.kyori.adventure.text.Component node, Style parentStyle, List<StyledToken> out) {
        if (node == null) {
            return;
        }
        Style style = parentStyle.merge(node.style());
        if (node instanceof TextComponent text && !text.content().isEmpty()) {
            String[] parts = text.content().split("(?<=\\s)|(?=\\s)");
            for (String part : parts) {
                if (!part.isEmpty()) {
                    out.add(new StyledToken(part, style));
                }
            }
        }
        for (net.kyori.adventure.text.Component child : node.children()) {
            walkTokens(child, style, out);
        }
    }

    private static int visibleLength(String s) {
        int n = 0;
        for (int i = 0; i < s.length(); i++) {
            if (!Character.isWhitespace(s.charAt(i))) {
                n++;
            }
        }
        return n;
    }
}
