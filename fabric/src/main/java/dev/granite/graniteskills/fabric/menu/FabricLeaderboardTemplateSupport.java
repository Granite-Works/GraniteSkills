package dev.granite.graniteskills.fabric.menu;

import dev.granite.graniteskills.api.skill.Skill;
import dev.granite.graniteskills.common.leaderboard.SkillValue;
import dev.granite.graniteskills.fabric.FabricGraniteSkills;
import dev.granite.graniteskills.fabric.command.FabricCommandLeaderboardText;
import dev.granite.graniteskills.fabric.text.FabricGraniteText;
import dev.granitelib.fabric.menu.GraniteContainerMenus;
import dev.granitelib.fabric.template.GraniteTemplateActionNames;
import dev.granitelib.fabric.template.GraniteTemplateItems;
import dev.granitelib.fabric.template.model.GraniteMenuTemplate;
import dev.granitelib.fabric.template.model.GraniteTemplateItem;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * Sprint 103: template-backed {@code leaderboard} (ranked rows + paging + refresh). On failure returns {@code false}
 * so {@link FabricLeaderboardMenuGui} uses the built-in path.
 */
public final class FabricLeaderboardTemplateSupport {

    public static final String TEMPLATE_RESOURCE_PATH = "assets/graniteskills/granite/templates/leaderboard.yml";

    private static final int SLOT_BACK = 45;
    private static final int SLOT_POWER = 46;
    private static final int SLOT_AVERAGE = 47;
    private static final int SLOT_PREV = 48;
    private static final int SLOT_REFRESH = 49;
    private static final int SLOT_NEXT = 50;
    private static final int SLOT_SKILL = 52;

    private static final int ENTRIES = FabricCommandLeaderboardText.ENTRIES_PER_PAGE;

    private static final String MENU_LOG = "leaderboard template";

    private FabricLeaderboardTemplateSupport() {}

    public static boolean tryOpen(
            ServerPlayer player,
            FabricGraniteSkills plugin,
            FabricLeaderboardMenuGui.Mode mode,
            @Nullable Skill skill,
            int page1,
            int page0,
            int maxPage0,
            List<SkillValue> slice,
            Locale lo) {
        try {
            return tryOpenInner(player, plugin, mode, skill, page1, page0, maxPage0, slice, lo);
        } catch (RuntimeException e) {
            plugin.logger().warn("leaderboard template render failed; using built-in menu", e);
            return false;
        }
    }

    private static boolean tryOpenInner(
            ServerPlayer player,
            FabricGraniteSkills plugin,
            FabricLeaderboardMenuGui.Mode mode,
            @Nullable Skill skill,
            int page1,
            int page0,
            int maxPage0,
            List<SkillValue> slice,
            Locale lo) {
        Optional<FabricGraniteMenuTemplateLoader.LoadedTemplate> loaded =
                plugin.menuTemplateRegistry().getLoadedTemplate("leaderboard");
        if (loaded.isEmpty()) {
            return false;
        }
        GraniteMenuTemplate template = loaded.get().template();

        if (!"leaderboard".equalsIgnoreCase(template.id())) {
            plugin.logger().warn(
                    "leaderboard template id must be 'leaderboard', got '" + template.id() + "'; using built-in menu");
            return false;
        }
        if (template.rows() != 6) {
            plugin.logger().warn(
                    "leaderboard template rows must be 6 for 6×9 menu, got " + template.rows() + "; using built-in menu");
            return false;
        }

        Optional<String> actionContract =
                FabricGraniteMenuTemplateActionContract.validateTemplateActions("leaderboard", template);
        if (actionContract.isPresent()) {
            plugin.logger().warn(MENU_LOG + ": " + actionContract.get() + "; using built-in menu");
            return false;
        }

        GraniteTemplateItem entryDef = GraniteTemplateItems.findLeaderboardEntryDefinition(template);
        if (entryDef == null) {
            plugin.logger().warn(
                    "leaderboard template: no entry row (key 'entry' or action leaderboard_row); using built-in menu");
            return false;
        }
        if (entryDef.slots().size() != ENTRIES) {
            plugin.logger().warn(
                    "leaderboard template: entry item must have exactly "
                            + ENTRIES
                            + " slots; got "
                            + entryDef.slots().size()
                            + "; using built-in menu");
            return false;
        }
        if (!entryDef.slots().equals(FabricLeaderboardMenuGui.builtinEntrySlots())) {
            plugin.logger().warn(
                    "leaderboard template: entry slots must match built-in two-row grid order; using built-in menu");
            return false;
        }

        boolean entryKeyed = entryDef == template.items().get("entry");
        boolean entryRowAction = GraniteTemplateItems.actionEquals(entryDef, GraniteTemplateActionNames.LEADERBOARD_ROW);
        if (!entryKeyed && !entryRowAction) {
            plugin.logger().warn(
                    "leaderboard template: entry grid must use YAML key 'entry' or action leaderboard_row; using built-in menu");
            return false;
        }

        Optional<Integer> backSlot =
                GraniteTemplateItems.firstSlotByPreferredKeyOrActions(
                        template, "back", List.of(GraniteTemplateActionNames.BACK));
        Optional<Integer> prevSlot =
                GraniteTemplateItems.firstSlotByPreferredKeyOrActions(
                        template, "previous", List.of(GraniteTemplateActionNames.PREVIOUS_PAGE));
        Optional<Integer> nextSlot =
                GraniteTemplateItems.firstSlotByPreferredKeyOrActions(
                        template, "next", List.of(GraniteTemplateActionNames.NEXT_PAGE));
        Optional<Integer> refreshSlot =
                GraniteTemplateItems.firstSlotByPreferredKeyOrActions(
                        template, "refresh", List.of(GraniteTemplateActionNames.REFRESH));
        Optional<Integer> powerSlot =
                GraniteTemplateItems.firstSlotByPreferredKeyOrActions(
                        template, "power", List.of(GraniteTemplateActionNames.LEADERBOARD_POWER));
        Optional<Integer> averageSlot =
                GraniteTemplateItems.firstSlotByPreferredKeyOrActions(
                        template, "average", List.of(GraniteTemplateActionNames.LEADERBOARD_AVERAGE));
        Optional<Integer> skillSlot =
                GraniteTemplateItems.firstSlotByPreferredKeyOrActions(
                        template, "skill", List.of(GraniteTemplateActionNames.LEADERBOARD_SKILL));
        if (backSlot.isEmpty() || prevSlot.isEmpty() || nextSlot.isEmpty() || refreshSlot.isEmpty()
                || powerSlot.isEmpty() || averageSlot.isEmpty() || skillSlot.isEmpty()) {
            plugin.logger().warn(
                    "leaderboard template: missing navigation item (back/previous/next/refresh/power/average/skill); using built-in menu");
            return false;
        }
        if (backSlot.get() != SLOT_BACK
                || prevSlot.get() != SLOT_PREV
                || refreshSlot.get() != SLOT_REFRESH
                || nextSlot.get() != SLOT_NEXT
                || powerSlot.get() != SLOT_POWER
                || averageSlot.get() != SLOT_AVERAGE
                || skillSlot.get() != SLOT_SKILL) {
            plugin.logger().warn(
                    "leaderboard template: nav slots must match built-in (back "
                            + SLOT_BACK
                            + ", power "
                            + SLOT_POWER
                            + ", average "
                            + SLOT_AVERAGE
                            + ", skill "
                            + SLOT_SKILL
                            + ", previous "
                            + SLOT_PREV
                            + ", refresh "
                            + SLOT_REFRESH
                            + ", next "
                            + SLOT_NEXT
                            + "); using built-in menu");
            return false;
        }

        GraniteTemplateItem backItem = template.items().get("back");
        GraniteTemplateItem prevItem = template.items().get("previous");
        GraniteTemplateItem nextItem = template.items().get("next");
        GraniteTemplateItem refreshItem = template.items().get("refresh");
        GraniteTemplateItem powerItem = template.items().get("power");
        GraniteTemplateItem averageItem = template.items().get("average");
        GraniteTemplateItem skillItem = template.items().get("skill");
        if (backItem == null || prevItem == null || nextItem == null || refreshItem == null
                || powerItem == null || averageItem == null || skillItem == null) {
            plugin.logger().warn(
                    "leaderboard template: require YAML keys back, previous, next, refresh, power, average, skill; using built-in menu");
            return false;
        }
        if (!GraniteTemplateItems.actionEquals(backItem, GraniteTemplateActionNames.BACK)
                || !GraniteTemplateItems.actionEquals(prevItem, GraniteTemplateActionNames.PREVIOUS_PAGE)
                || !GraniteTemplateItems.actionEquals(nextItem, GraniteTemplateActionNames.NEXT_PAGE)
                || !GraniteTemplateItems.actionEquals(refreshItem, GraniteTemplateActionNames.REFRESH)
                || !GraniteTemplateItems.actionEquals(powerItem, GraniteTemplateActionNames.LEADERBOARD_POWER)
                || !GraniteTemplateItems.actionEquals(averageItem, GraniteTemplateActionNames.LEADERBOARD_AVERAGE)
                || !GraniteTemplateItems.actionEquals(skillItem, GraniteTemplateActionNames.LEADERBOARD_SKILL)) {
            plugin.logger().warn(
                    "leaderboard template: navigation actions must be back, previous_page, next_page, refresh, leaderboard_power, leaderboard_average, leaderboard_skill; using built-in menu");
            return false;
        }

        int back = backSlot.get();
        int prev = prevSlot.get();
        int next = nextSlot.get();
        int refreshS = refreshSlot.get();

        Map<String, String> globalPh = buildGlobalPlaceholders(mode, skill, page0, maxPage0, lo, plugin);

        String titleLine = leaderboardTitleBaseString(mode, skill, lo, plugin);
        Component titleBase = FabricMenuTitles.fromLeaderboardContextLine(titleLine);
        Component pageTitle = FabricListMenuPaging.appendPageToTitleIfNeeded(titleBase, page0, maxPage0);

        Optional<ItemStack> fillBase =
                FabricGraniteTemplateStacks.buildFillStack(template.fill(), globalPh, plugin, MENU_LOG);
        if (template.fill().isPresent() && fillBase.isEmpty()) {
            return false;
        }

        List<ItemStack> rowStacks = new ArrayList<>(slice.size());
        for (int i = 0; i < slice.size() && i < ENTRIES; i++) {
            SkillValue sv = slice.get(i);
            int rank = FabricCommandLeaderboardText.globalRank1Based(page1, i, ENTRIES);
            String name = FabricCommandLeaderboardText.resolvePlayerName(plugin.getServer(), sv.id());
            String value = FabricLeaderboardMenuGui.valueLine(sv, mode, lo, plugin);
            Map<String, String> rowPh = new HashMap<>(globalPh);
            rowPh.put("rank", String.valueOf(rank));
            rowPh.put("player", name);
            rowPh.put("value", value);
            Optional<ItemStack> rowStack =
                    FabricGraniteTemplateStacks.buildTemplateItemStack(
                            entryDef, rowPh, plugin, MENU_LOG, "items.entry.row");
            if (rowStack.isEmpty()) {
                return false;
            }
            rowStacks.add(
                    FabricLeaderboardMenuGui.withLeaderboardHead(
                            rowStack.get(), plugin.getServer(), sv.id()));
        }

        Optional<ItemStack> backStack =
                FabricGraniteTemplateStacks.buildTemplateItemStack(
                        backItem, globalPh, plugin, MENU_LOG, "items.back");
        if (backStack.isEmpty()) {
            return false;
        }
        Optional<ItemStack> refreshStack =
                FabricGraniteTemplateStacks.buildTemplateItemStack(
                        refreshItem, globalPh, plugin, MENU_LOG, "items.refresh");
        if (refreshStack.isEmpty()) {
            return false;
        }
        Optional<ItemStack> powerStack =
                FabricGraniteTemplateStacks.buildTemplateItemStack(
                        powerItem, globalPh, plugin, MENU_LOG, "items.power");
        Optional<ItemStack> averageStack =
                FabricGraniteTemplateStacks.buildTemplateItemStack(
                        averageItem, globalPh, plugin, MENU_LOG, "items.average");
        Optional<ItemStack> skillStack =
                FabricGraniteTemplateStacks.buildTemplateItemStack(
                        skillItem, globalPh, plugin, MENU_LOG, "items.skill");
        if (powerStack.isEmpty() || averageStack.isEmpty() || skillStack.isEmpty()) {
            return false;
        }
        int powerS = powerSlot.get();
        int averageS = averageSlot.get();
        int skillS = skillSlot.get();

        Optional<ItemStack> prevStackOpt = Optional.empty();
        Optional<ItemStack> nextStackOpt = Optional.empty();
        if (maxPage0 > 0) {
            if (page0 > 0) {
                Optional<ItemStack> ps =
                        FabricGraniteTemplateStacks.buildTemplateItemStack(
                                prevItem, globalPh, plugin, MENU_LOG, "items.previous");
                if (ps.isEmpty()) {
                    return false;
                }
                prevStackOpt = ps;
            }
            if (page0 < maxPage0) {
                Optional<ItemStack> ns =
                        FabricGraniteTemplateStacks.buildTemplateItemStack(
                                nextItem, globalPh, plugin, MENU_LOG, "items.next");
                if (ns.isEmpty()) {
                    return false;
                }
                nextStackOpt = ns;
            }
        }

        final int fPage1 = page1;
        final int fPage0 = page0;
        final int fMax0 = maxPage0;
        final FabricLeaderboardMenuGui.Mode fMode = mode;
        @Nullable final Skill fSkill = skill;
        final int fPower = powerS;
        final int fAverage = averageS;
        final int fSkillSlot = skillS;
        final ItemStack fPowerStack = powerStack.get();
        final ItemStack fAverageStack = averageStack.get();
        final ItemStack fSkillStack = skillStack.get();
        final Optional<ItemStack> fPrevOpt = prevStackOpt;
        final Optional<ItemStack> fNextOpt = nextStackOpt;

        GraniteContainerMenus.openClickable9x6(
                player,
                pageTitle,
                inv -> {
                    if (fillBase.isPresent()) {
                        ItemStack fill = fillBase.get();
                        for (int s = 0; s < FabricMenuSlotLayout.TOP_SLOTS; s++) {
                            inv.setItem(s, fill.copy());
                        }
                    } else {
                        for (int s = 0; s < FabricMenuSlotLayout.TOP_SLOTS; s++) {
                            inv.setItem(s, ItemStack.EMPTY);
                        }
                    }
                    for (int i = 0; i < rowStacks.size(); i++) {
                        inv.setItem(entryDef.slots().get(i), rowStacks.get(i).copy());
                    }
                    inv.setItem(back, backStack.get().copy());
                    inv.setItem(refreshS, refreshStack.get().copy());
                    inv.setItem(fPower, fPowerStack.copy());
                    inv.setItem(fAverage, fAverageStack.copy());
                    inv.setItem(fSkillSlot, fSkillStack.copy());
                    if (fMax0 > 0) {
                        fPrevOpt.ifPresent(st -> inv.setItem(prev, st.copy()));
                        fNextOpt.ifPresent(st -> inv.setItem(next, st.copy()));
                    }
                },
                (topSlot, pl, b, t) -> {
                    if (!FabricMenuClicks.activates(t)) {
                        return;
                    }
                    if (topSlot == back) {
                        plugin.getScheduler()
                                .executeSync(
                                        () -> {
                                            if (!FabricMenuNavigation.back(pl, plugin)) {
                                                FabricGraniteSkillsMenus.open(FabricMenuKeys.SKILLS, pl, plugin);
                                            }
                                        });
                        return;
                    }
                    if (topSlot == fPower) {
                        plugin.getScheduler().executeSync(() -> FabricLeaderboardMenuGui.open(pl, plugin, FabricLeaderboardMenuGui.Mode.POWER, null, 1));
                        return;
                    }
                    if (topSlot == fAverage) {
                        plugin.getScheduler().executeSync(() -> FabricLeaderboardMenuGui.open(pl, plugin, FabricLeaderboardMenuGui.Mode.AVERAGE, null, 1));
                        return;
                    }
                    if (topSlot == fSkillSlot) {
                        Skill nextSkill = FabricLeaderboardMenuGui.nextListedSkill(plugin, fMode == FabricLeaderboardMenuGui.Mode.SKILL ? fSkill : null);
                        if (nextSkill != null) {
                            plugin.getScheduler().executeSync(() -> FabricLeaderboardMenuGui.open(pl, plugin, FabricLeaderboardMenuGui.Mode.SKILL, nextSkill, 1));
                        }
                        return;
                    }
                    if (topSlot == refreshS) {
                        plugin.getScheduler()
                                .executeSync(() -> FabricLeaderboardMenuGui.open(pl, plugin, fMode, fSkill, fPage1));
                        return;
                    }
                    if (fMax0 > 0) {
                        if (topSlot == prev) {
                            if (fPage0 > 0) {
                                plugin.getScheduler()
                                        .executeSync(
                                                () ->
                                                        FabricLeaderboardMenuGui.open(
                                                                pl, plugin, fMode, fSkill, fPage1 - 1));
                            }
                            return;
                        }
                        if (topSlot == next) {
                            if (fPage0 < fMax0) {
                                plugin.getScheduler()
                                        .executeSync(
                                                () ->
                                                        FabricLeaderboardMenuGui.open(
                                                                pl, plugin, fMode, fSkill, fPage1 + 1));
                            }
                        }
                    }
                });
        return true;
    }

    private static Map<String, String> buildGlobalPlaceholders(
            FabricLeaderboardMenuGui.Mode mode,
            @Nullable Skill skill,
            int page0,
            int maxPage0,
            Locale lo,
            FabricGraniteSkills plugin) {
        Map<String, String> m = new HashMap<>();
        m.put(
                "leaderboard_title",
                leaderboardTitleBaseString(mode, skill, lo, plugin));
        m.put("leaderboard_type", leaderboardTypeLabel(mode, skill, lo, plugin));
        m.put("skill", skillKey(mode, skill));
        m.put("skill_display", skillDisplayPlaceholder(mode, skill, lo, plugin));
        m.put("page", String.valueOf(page0 + 1));
        m.put("total_pages", String.valueOf(maxPage0 + 1));
        return m;
    }

    private static String leaderboardTitleBaseString(
            FabricLeaderboardMenuGui.Mode mode,
            @Nullable Skill skill,
            Locale lo,
            FabricGraniteSkills plugin) {
        return switch (mode) {
            case POWER ->
                    FabricGraniteText.key("graniteskills.granite.menu.leaderboard_title_power").getString();
            case AVERAGE ->
                    FabricGraniteText.key("graniteskills.granite.menu.leaderboard_title_average").getString();
            case SKILL -> {
                String sname =
                        skill == null
                                ? "?"
                                : plugin.getMessageProvider().getSkillDisplayName(skill, lo, true);
                yield FabricGraniteText.key("graniteskills.granite.menu.leaderboard_title_skill", sname).getString();
            }
        };
    }

    private static String leaderboardTypeLabel(
            FabricLeaderboardMenuGui.Mode mode,
            @Nullable Skill skill,
            Locale lo,
            FabricGraniteSkills plugin) {
        return switch (mode) {
            case POWER -> "Power";
            case AVERAGE -> "Skill average";
            case SKILL -> skill == null ? "?" : plugin.getMessageProvider().getSkillDisplayName(skill, lo, true);
        };
    }

    private static String skillKey(FabricLeaderboardMenuGui.Mode mode, @Nullable Skill skill) {
        if (mode != FabricLeaderboardMenuGui.Mode.SKILL || skill == null) {
            return "";
        }
        return skill.getId().getSimpleName();
    }

    private static String skillDisplayPlaceholder(
            FabricLeaderboardMenuGui.Mode mode,
            @Nullable Skill skill,
            Locale lo,
            FabricGraniteSkills plugin) {
        return switch (mode) {
            case POWER -> "";
            case AVERAGE -> "Skill average";
            case SKILL -> skill == null ? "?" : plugin.getMessageProvider().getSkillDisplayName(skill, lo, true);
        };
    }
}
