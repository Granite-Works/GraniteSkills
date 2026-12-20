package dev.granite.graniteskills.common.ui;

import com.google.common.collect.Sets;
import dev.granite.graniteskills.api.skill.Skill;
import dev.granite.graniteskills.api.util.NumberUtil;
import dev.granite.graniteskills.common.GraniteSkillsPlugin;
import dev.granite.graniteskills.common.config.Option;
import dev.granite.graniteskills.common.hooks.PlaceholderHook;
import dev.granite.graniteskills.common.message.type.ActionBarMessage;
import dev.granite.graniteskills.common.message.type.SidebarMessage;
import dev.granite.graniteskills.common.scheduler.TaskRunnable;
import dev.granite.graniteskills.common.ui.UiProvider.FormatType;
import dev.granite.graniteskills.common.user.User;
import dev.granite.graniteskills.common.util.text.TextUtil;
import org.jetbrains.annotations.NotNull;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

public abstract class ActionBarManager {

    public static final int PAUSE_MS = 750;
    /**
     * Matches Java client {@code net.minecraft.client.gui.Hud#setOverlayMessage} → {@code overlayMessageTime = 60}
     * (MC 26.3 sources), decremented each client tick with opacity falling over the final 20 ticks.
     */
    public static final int VANILLA_OVERLAY_MESSAGE_TICKS = 60;
  /**
     * Idle HP/mana stays suppressed until this long after the last non-empty external action-bar update
     * (extended on repeated traffic). Non-vanilla routes (e.g. Geyser) may differ.
     */
    public static final long EXTERNAL_OVERLAY_GAP_NANOS = VANILLA_OVERLAY_MESSAGE_TICKS * 50_000_000L;
    protected final GraniteSkillsPlugin plugin;
    private final UiProvider uiProvider;

    public static final int SMART_JOIN_TICKS = 100;
    public static final int SMART_HEALTH_TICKS = 100;
    public static final int SMART_MANA_TICKS = 100;
    public static final int SMART_COMBAT_TICKS = 120;

    private final Set<UUID> isPaused = Sets.newConcurrentHashSet();
    private final Set<UUID> isGainingXp = Sets.newConcurrentHashSet();
    private final Map<UUID, Integer> timer = new ConcurrentHashMap<>();
    private final Map<UUID, Integer> currentAction = new ConcurrentHashMap<>();
    private final Map<Locale, String> idleMessageCache = new ConcurrentHashMap<>();
    private final Map<UUID, Integer> smartRemainingTicks = new ConcurrentHashMap<>();
    private final Map<UUID, String> lastDisplayedTuple = new ConcurrentHashMap<>();
    private final Map<UUID, String> lastWorld = new ConcurrentHashMap<>();
    /** Monotonic {@link System#nanoTime()} deadline when {@link #currentServerTick()} is unavailable (tests). */
    private final Map<UUID, Long> externalOverlayUntilNanos = new ConcurrentHashMap<>();
    /** Server tick deadline for Smart decay during external occupancy (fabric uses live tick count). */
    private final Map<UUID, Integer> externalOverlayUntilTick = new ConcurrentHashMap<>();
    /** Server tick deadline before idle HP/mana may resume (hold + optional quiet ticks). */
    private final Map<UUID, Integer> idleSuppressedUntilTick = new ConcurrentHashMap<>();
    private final Set<UUID> idlePromptNow = Sets.newConcurrentHashSet();
    private volatile int lastServerTick;

    public ActionBarManager(GraniteSkillsPlugin plugin, UiProvider uiProvider) {
        this.plugin = plugin;
        this.uiProvider = uiProvider;
        startTimerCountdown();
        startUpdatingIdleActionBar();
    }

    public void startTimerCountdown() {
        var task = new TaskRunnable() {
            @Override
            public void run() {
                if (!plugin.configBoolean(Option.ACTION_BAR_ENABLED)) {
                    return;
                }

                for (User user : plugin.getUserManager().getOnlineUsers()) {
                    UUID uuid = user.getUuid();
                    Integer time = timer.get(uuid);
                    if (time != null) {
                        if (time > 0) {
                            timer.put(uuid, time - 1);
                        }
                    } else {
                        timer.put(uuid, 0);
                    }
                }
            }
        };
        plugin.getScheduler().timerSync(task, 0, 2 * 50L, TimeUnit.MILLISECONDS);
    }

    public void startUpdatingIdleActionBar() {
        var task = new TaskRunnable() {
            @Override
            public void run() {
                if (!plugin.configBoolean(Option.ACTION_BAR_IDLE) || !plugin.configBoolean(Option.ACTION_BAR_ENABLED)) {
                    for (User user : plugin.getUserManager().getOnlineUsers()) {
                        uiProvider.hideGraniteSidebar(user);
                    }
                    return;
                }
                for (User user : plugin.getUserManager().getOnlineUsers()) {
                    UUID uuid = user.getUuid();
                    if (!user.isActionBarEnabled(ActionBarType.IDLE)) {
                        uiProvider.hideGraniteSidebar(user);
                        continue;
                    }
                    if (plugin.getWorldManager().isDisabledWorld(getWorldName(user))) {
                        uiProvider.hideGraniteSidebar(user);
                        continue;
                    }

                    if (!currentAction.containsKey(uuid)) {
                        currentAction.put(uuid, 0);
                    }
                    if (isGainingXp.contains(uuid)) {
                        uiProvider.hideGraniteSidebar(user);
                        continue;
                    }
                    if (isPaused.contains(uuid) && !hasVisibleManaAbilityRows(user)) {
                        uiProvider.hideGraniteSidebar(user);
                        continue;
                    }
                    ActionBarIdleMode mode = user.getActionBarIdleMode();
                    if (mode == ActionBarIdleMode.OFF) {
                        uiProvider.hideGraniteSidebar(user);
                        continue;
                    }
                    updateIdleSidebarForUser(user);
                }
            }
        };
        if (plugin.configBoolean(Option.ACTION_BAR_UPDATE_ASYNC)) {
            plugin.getScheduler().timerAsync(task, 0, plugin.configInt(Option.ACTION_BAR_UPDATE_PERIOD) * 50L, TimeUnit.MILLISECONDS);
        } else {
            plugin.getScheduler().timerSync(task, 0, plugin.configInt(Option.ACTION_BAR_UPDATE_PERIOD) * 50L, TimeUnit.MILLISECONDS);
        }
    }

    public void sendXpActionBar(User user, Skill skill, double currentXp, double levelXp, double xpGained, int level, boolean maxed, double income) {
        ActionBarType sendType = maxed ? ActionBarType.MAXED : ActionBarType.XP;
        // Return if the type is disabled in config
        if (!plugin.configBoolean(sendType.getOption()) || !plugin.configBoolean(Option.ACTION_BAR_ENABLED)) {
            return;
        }

        // Return if player has it disabled
        if (!user.isActionBarEnabled(sendType)) {
            return;
        }

        UUID uuid = user.getUuid();
        if (isPaused.contains(uuid)) {
            return;
        }
        // Set timer and is gaining xp
        isGainingXp.add(uuid);
        timer.put(uuid, 20);

        // Increment action number
        int thisAction = currentAction.getOrDefault(uuid, 0) + 1;
        currentAction.put(uuid, thisAction);
        // Schedule timer task to update action bar
        plugin.getScheduler().timerSync(
                new TaskRunnable() {
                    @Override
                    public void run() {
                        if (!isGainingXp.contains(uuid)) {
                            cancel();
                            return;
                        }
                        // Cancel if a later action bar is sent
                        Integer actionNum = currentAction.get(uuid);
                        if (actionNum == null) {
                            cancel();
                            return;
                        }
                        if (thisAction != actionNum) {
                            cancel();
                            return;
                        }

                        String message = getXpActionBarMessage(user, skill, currentXp, levelXp, xpGained, level, maxed, income);
                        uiProvider.sendActionBar(user, message);
                    }
                }, 0, plugin.configInt(Option.ACTION_BAR_UPDATE_PERIOD) * 50L, TimeUnit.MILLISECONDS);
        // Schedule task to stop updating action bar
        plugin.getScheduler().scheduleSync(() -> {
            Integer timerNum = timer.get(uuid);
            if (timerNum != null) {
                if (timerNum.equals(0)) {
                    isGainingXp.remove(uuid);
                }
            }
        }, 41 * 50L, TimeUnit.MILLISECONDS);
    }

    /**
     * Opens the Smart idle window for the given number of ticks. Always and Off ignore the window.
     */
    public void openSmartWindow(User user, int ticks) {
        if (user.getActionBarIdleMode() != ActionBarIdleMode.SMART) {
            return;
        }
        UUID uuid = user.getUuid();
        smartRemainingTicks.merge(uuid, ticks, Math::max);
    }

    /** Next idle tick sends HP/mana immediately (Always mode selection, etc.). */
    public void requestIdlePrompt(User user) {
        if (user.getActionBarIdleMode() == ActionBarIdleMode.OFF) {
            return;
        }
        idlePromptNow.add(user.getUuid());
        plugin.getScheduler().scheduleSync(() -> refreshIdleSidebar(user), 0, TimeUnit.MILLISECONDS);
    }

    /** Pushes Granite sidebar when idle rules allow (e.g. mana-ability readiness without waiting for the timer). */
    public void refreshIdleSidebar(User user) {
        if (user.getActionBarIdleMode() == ActionBarIdleMode.OFF) {
            return;
        }
        plugin.getScheduler().scheduleSync(() -> updateIdleSidebarForUser(user), 0, TimeUnit.MILLISECONDS);
    }

    private void updateIdleSidebarForUser(User user) {
        UUID uuid = user.getUuid();
        if (!plugin.configBoolean(Option.ACTION_BAR_IDLE) || !plugin.configBoolean(Option.ACTION_BAR_ENABLED)) {
            uiProvider.hideGraniteSidebar(user);
            return;
        }
        if (!user.isActionBarEnabled(ActionBarType.IDLE)) {
            uiProvider.hideGraniteSidebar(user);
            return;
        }
        if (plugin.getWorldManager().isDisabledWorld(getWorldName(user))) {
            uiProvider.hideGraniteSidebar(user);
            return;
        }
        if (!currentAction.containsKey(uuid)) {
            currentAction.put(uuid, 0);
        }
        if (isGainingXp.contains(uuid)) {
            uiProvider.hideGraniteSidebar(user);
            return;
        }
        if (isPaused.contains(uuid) && !hasVisibleManaAbilityRows(user)) {
            uiProvider.hideGraniteSidebar(user);
            return;
        }
        ActionBarIdleMode mode = user.getActionBarIdleMode();
        if (mode == ActionBarIdleMode.OFF) {
            uiProvider.hideGraniteSidebar(user);
            return;
        }
        boolean smartAllows = refreshSmartWindow(user, uuid);
        if (mode == ActionBarIdleMode.SMART && isIdleSuppressedByExternal(uuid)) {
            tickSmartWindowWhileSuppressed(user, uuid);
        }
        if (mode == ActionBarIdleMode.SMART && !smartAllows) {
            uiProvider.hideGraniteSidebar(user);
            return;
        }
        pushSidebar(user);
        idlePromptNow.remove(uuid);
    }

    private boolean hasVisibleManaAbilityRows(User user) {
        return !SidebarManaAbilityRows.buildRows(plugin, user, user.getLocale()).isEmpty();
    }

    /**
     * Non-empty external action-bar content; does not refresh the Smart idle window.
     * Tracked even when idle HP/mana is Off so mode changes during external text are handled.
     */
    public void noteExternalOverlayContent(User user) {
        UUID uuid = user.getUuid();
        int holdTicks = configuredExternalHoldTicks();
        int quietTicks = configuredExternalQuietTicks();
        int tick = currentServerTick();
        if (tick > 0) {
            externalOverlayUntilTick.merge(uuid, tick + holdTicks, Math::max);
            idleSuppressedUntilTick.merge(uuid, tick + holdTicks + quietTicks, Math::max);
            return;
        }
        long until = System.nanoTime() + holdTicks * 50_000_000L;
        externalOverlayUntilNanos.merge(uuid, until, Math::max);
    }

    /** Explicit clear on the action-bar route (empty overlay / action-bar packet). */
    public void noteExternalOverlayClear(User user) {
        UUID uuid = user.getUuid();
        externalOverlayUntilNanos.remove(uuid);
        externalOverlayUntilTick.remove(uuid);
        idleSuppressedUntilTick.remove(uuid);
    }

    public boolean isExternalOverlayActive(UUID uuid) {
        int tick = currentServerTick();
        if (tick > 0) {
            Integer until = externalOverlayUntilTick.get(uuid);
            return until != null && tick < until;
        }
        purgeExpiredExternal(uuid);
        Long until = externalOverlayUntilNanos.get(uuid);
        return until != null && System.nanoTime() <= until;
    }

    /** Whether Granite idle overlay must stay off for external/readability reasons. */
    public boolean isIdleSuppressedByExternal(UUID uuid) {
        int tick = currentServerTick();
        if (tick > 0) {
            Integer quiet = idleSuppressedUntilTick.get(uuid);
            if (quiet != null && tick < quiet) {
                return true;
            }
        }
        return isExternalOverlayActive(uuid);
    }

    public void setServerTick(int tick) {
        lastServerTick = tick;
    }

    protected int currentServerTick() {
        return lastServerTick;
    }

    private int configuredExternalHoldTicks() {
        int configured = plugin.configInt(Option.ACTION_BAR_EXTERNAL_OVERLAY_HOLD_TICKS);
        if (configured <= 0) {
            return VANILLA_OVERLAY_MESSAGE_TICKS;
        }
        return configured;
    }

    private int configuredExternalQuietTicks() {
        return Math.max(0, plugin.configInt(Option.ACTION_BAR_EXTERNAL_OVERLAY_QUIET_TICKS));
    }

  /** Whether a deferred {@link #requestIdlePrompt} is waiting for external text to end. */
    public boolean hasDeferredIdlePrompt(UUID uuid) {
        return idlePromptNow.contains(uuid);
    }

    private void purgeExpiredExternal(UUID uuid) {
        Long until = externalOverlayUntilNanos.get(uuid);
        if (until != null && System.nanoTime() > until) {
            externalOverlayUntilNanos.remove(uuid, until);
        }
    }

    /** Smart countdown continues while idle HP/mana is deferred for external overlay traffic. */
    private void tickSmartWindowWhileSuppressed(User user, UUID uuid) {
        if (user.getActionBarIdleMode() != ActionBarIdleMode.SMART) {
            return;
        }
        int left = smartRemainingTicks.getOrDefault(uuid, 0);
        if (left <= 0) {
            return;
        }
        int period = Math.max(1, plugin.configInt(Option.ACTION_BAR_UPDATE_PERIOD));
        smartRemainingTicks.put(uuid, Math.max(0, left - period));
    }

    private boolean refreshSmartWindow(User user, UUID uuid) {
        String world = getWorldName(user);
        String previousWorld = lastWorld.put(uuid, world);
        if (previousWorld == null || !previousWorld.equals(world)) {
            openSmartWindow(user, SMART_JOIN_TICKS);
        }
        if (user.getActionBarIdleMode() == ActionBarIdleMode.SMART
                && SidebarManaAbilityRows.holdsSmartWindow(plugin, user)) {
            int period = Math.max(1, plugin.configInt(Option.ACTION_BAR_UPDATE_PERIOD));
            openSmartWindow(user, Math.max(SMART_MANA_TICKS, period * 4));
        }
        String tuple = getHp(user) + "|" + getMaxHp(user) + "|" + getMana(user) + "|" + getMaxMana(user);
        String previousTuple = lastDisplayedTuple.put(uuid, tuple);
        if (previousTuple != null && !previousTuple.equals(tuple)) {
            int ticks = tupleHealthChanged(previousTuple, tuple) ? SMART_HEALTH_TICKS : SMART_MANA_TICKS;
            openSmartWindow(user, ticks);
        }
        if (user.getActionBarIdleMode() != ActionBarIdleMode.SMART) {
            return true;
        }
        int left = smartRemainingTicks.getOrDefault(uuid, 0);
        if (left <= 0) {
            return false;
        }
        int period = Math.max(1, plugin.configInt(Option.ACTION_BAR_UPDATE_PERIOD));
        smartRemainingTicks.put(uuid, Math.max(0, left - period));
        return true;
    }

    private static boolean tupleHealthChanged(String previous, String current) {
        String[] oldParts = previous.split("\\|", -1);
        String[] newParts = current.split("\\|", -1);
        if (oldParts.length < 2 || newParts.length < 2) {
            return true;
        }
        return !oldParts[0].equals(newParts[0]) || !oldParts[1].equals(newParts[1]);
    }

    public void resetActionBars() {
        isGainingXp.clear();
        timer.clear();
        currentAction.clear();
        isPaused.clear();
        smartRemainingTicks.clear();
        lastDisplayedTuple.clear();
        lastWorld.clear();
        externalOverlayUntilNanos.clear();
        idlePromptNow.clear();
        clearMessageCache();
    }

    private static final String FALLBACK_SIDEBAR_TITLE = "<gold><bold>GRANITE SKILLS";
    private static final String FALLBACK_SIDEBAR_HP = "<red>❤ Health <white>{hp}<gray>/<white>{max_hp}";
    private static final String FALLBACK_SIDEBAR_MANA = "<aqua>✦ Mana <white>{mana}<gray>/<white>{max_mana}";

    private void pushSidebar(User user) {
        Locale locale = user.getLocale();
        String title = sidebarTemplate(SidebarMessage.TITLE, locale, FALLBACK_SIDEBAR_TITLE);
        String hpBase = legacyStatTemplate(SidebarMessage.HP, locale, FALLBACK_SIDEBAR_HP, true);
        String manaBase = legacyStatTemplate(SidebarMessage.MANA, locale, FALLBACK_SIDEBAR_MANA, false);
        String hp = TextUtil.replace(hpBase, "{hp}", getHp(user), "{max_hp}", getMaxHp(user));
        String mana = TextUtil.replace(manaBase, "{mana}", getMana(user), "{max_mana}", getMaxMana(user));
        hp = replacePlaceholderApi(user, hp);
        mana = replacePlaceholderApi(user, mana);
        List<String> abilityRows = SidebarManaAbilityRows.buildRows(plugin, user, locale);
        List<String> extra = new ArrayList<>();
        if (!abilityRows.isEmpty()) {
            String spacer =
                    sidebarTemplate(
                            SidebarMessage.SPACER, locale, SidebarManaAbilityRows.FALLBACK_SPACER);
            extra.add(spacer);
            extra.addAll(abilityRows);
        }
        if (plugin.configBoolean(Option.ACTION_BAR_FORMAT_LAST)) {
            title = plugin.getMessageProvider().applyFormatting(title);
            hp = plugin.getMessageProvider().applyFormatting(hp);
            mana = plugin.getMessageProvider().applyFormatting(mana);
            extra.replaceAll(line -> plugin.getMessageProvider().applyFormatting(line));
        }
        uiProvider.showGraniteSidebar(user, new GraniteSidebarContent(title, hp, mana, extra));
    }

    private String sidebarTemplate(SidebarMessage key, Locale locale, String fallback) {
        String raw = plugin.getMessageProvider().getRaw(key, locale);
        if (raw == null || raw.isEmpty() || raw.equals(key.getPath())) {
            return fallback;
        }
        return raw;
    }

    /**
     * Keeps owner custom hp/mana lines, but upgrades bundled 2.3.258–2.3.259 placeholders that omitted ❤ / ✦.
     */
    private String legacyStatTemplate(SidebarMessage key, Locale locale, String fallback, boolean health) {
        String raw = sidebarTemplate(key, locale, fallback);
        if (health && raw.contains("Health") && !raw.contains("❤")) {
            return fallback;
        }
        if (!health && raw.contains("Mana") && !raw.contains("✦")) {
            return fallback;
        }
        return raw;
    }

    public void resetActionBar(User user) {
        UUID uuid = user.getUuid();
        isGainingXp.remove(uuid);
        timer.remove(uuid);
        currentAction.remove(uuid);
        isPaused.remove(uuid);
        externalOverlayUntilNanos.remove(uuid);
        idlePromptNow.remove(uuid);
        uiProvider.hideGraniteSidebar(user);
    }

    public boolean isPaused(User user) {
        return user != null && isPaused.contains(user.getUuid());
    }

    public boolean isGainingXp(User user) {
        return user != null && isGainingXp.contains(user.getUuid());
    }

    public void setPaused(User user, int time, TimeUnit timeUnit) {
        UUID uuid = user.getUuid();
        isPaused.add(uuid);
        Integer action = currentAction.get(uuid);
        if (action != null) {
            currentAction.put(uuid, action + 1);
        } else {
            currentAction.put(uuid, 0);
        }
        int thisAction = this.currentAction.get(uuid);
        plugin.getScheduler().scheduleSync(() -> {
            Integer actionBarCurrentAction = currentAction.get(uuid);
            if (actionBarCurrentAction != null) {
                if (thisAction == actionBarCurrentAction) {
                    isPaused.remove(uuid);
                }
            }
        }, time, timeUnit);
    }

    public void sendAbilityActionBar(User user, String message) {
        if (!user.isActionBarEnabled(ActionBarType.ABILITY)) return;

        boolean formatLast = plugin.configBoolean(Option.ACTION_BAR_FORMAT_LAST);

        String base;
        if (formatLast) {
            base = plugin.getMessageProvider().getRaw(ActionBarMessage.ABILITY, user.getLocale());
        } else {
            base = plugin.getMsg(ActionBarMessage.ABILITY, user.getLocale());
        }

        String actionBarText = TextUtil.replace(base, "{message}", message);
        actionBarText = replacePlaceholderApi(user, actionBarText);

        if (formatLast) {
            actionBarText = plugin.getMessageProvider().applyFormatting(actionBarText);
        }

        plugin.getUiProvider().sendActionBar(user, actionBarText);
        setPaused(user, PAUSE_MS, TimeUnit.MILLISECONDS);
    }

    private String getXpActionBarMessage(User user, Skill skill, double currentXp, double levelXp, double xpGained, int level, boolean maxed, double income) {
        ActionBarMessage messageKey = maxed ? ActionBarMessage.MAXED : ActionBarMessage.XP;
        Locale locale = user.getLocale();

        boolean formatLast = plugin.configBoolean(Option.ACTION_BAR_FORMAT_LAST);

        String base;
        if (formatLast) {
            base = plugin.getMessageProvider().getRaw(messageKey, locale);
        } else {
            base = plugin.getMsg(messageKey, locale);
        }

        // Replace built in placeholders
        String message = TextUtil.replace(base,
                "{xp_gained}", xpGained > 0 ? "+" + NumberUtil.format1(xpGained) : NumberUtil.format1(xpGained),
                "{skill}", skill.getDisplayName(locale),
                "{current_xp}", plugin.getUiProvider().getFormat(FormatType.XP).format(currentXp),
                "{level_xp}", NumberUtil.format1(levelXp),
                "{skill_level}", String.valueOf(level),
                "{income}", plugin.getUiProvider().getFormat(FormatType.MONEY).format(income));
        // Replace PlaceholderAPI placeholders
        message = replacePlaceholderApi(user, message);

        if (formatLast) {
            message = plugin.getMessageProvider().applyFormatting(message);
        }

        return message;
    }

    @NotNull
    public abstract String getHp(User user);

    @NotNull
    public abstract String getMaxHp(User user);

    @NotNull
    public abstract String getWorldName(User user);

    private String getMana(User user) {
        return String.valueOf((int) Math.floor(user.getMana()));
    }

    private String getMaxMana(User user) {
        return String.valueOf((int) Math.floor(user.getMaxMana()));
    }

    private String replacePlaceholderApi(User user, String message) {
        if (plugin.getHookManager().isRegistered(PlaceholderHook.class) && plugin.configBoolean(Option.ACTION_BAR_PLACEHOLDER_API)) {
            return plugin.getHookManager().getHook(PlaceholderHook.class).setPlaceholders(user, message);
        }
        return message;
    }

    public void clearMessageCache() {
        idleMessageCache.clear();
    }

}
