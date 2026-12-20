package dev.granite.graniteskills.common.source;

import java.util.Map;

/** Legacy AuraSkills anvil source keys retained on disk beside {@code *_per_level} canonical ids. */
public final class SourceLegacyAnvilIds {

    public static final Map<String, String> LEGACY_TO_CANONICAL = Map.of(
            "combine_books", "combine_books_per_level",
            "combine_weapon", "combine_weapon_per_level",
            "combine_armor", "combine_armor_per_level",
            "combine_tool", "combine_tool_per_level",
            "grindstone", "grindstone_per_level",
            "grindstone_levels", "grindstone_per_level",
            "grindstone_level", "grindstone_per_level");

    private SourceLegacyAnvilIds() {
    }

    public static boolean isSupersededLegacy(String sourceKey, java.util.Set<String> loadedKeys) {
        String canonical = LEGACY_TO_CANONICAL.get(sourceKey);
        return canonical != null && loadedKeys.contains(canonical);
    }
}
