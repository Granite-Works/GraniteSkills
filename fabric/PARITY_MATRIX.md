# Granite Skills — Paper vs Fabric parity matrix

Audit of `main` at `c6b90fa2` (2026-12-26). Paper = `bukkit/` + `api-bukkit/`; Fabric = `fabric/` + GraniteLib. Shared `common/` logic counts for both.

**Scope:** core features, menus, and functions. Third-party integrations (Vault/economy, PlaceholderAPI, WorldGuard, LuckPerms hook, MythicMobs, Slimefun, Towny, Nexo, hologram plugins, Jobs plugins) are **Excluded** by owner decision and are not tracked as gaps.

**Statuses:** `Parity` same behavior · `Partial` present but behaves differently · `Missing` absent on Fabric · `Fabric-only` Fabric addition · `Excluded` out of scope. Rows marked **✔** were re-verified by hand against code; the rest come from read-only area audits and should be confirmed when the item is picked up.

This file supersedes the gap lists in `PARITY_BACKLOG.md` where they disagree.

## Summary

| Area | Parity | Partial | Missing | Fabric-only |
|---|---|---|---|---|
| XP sources, progression, anti-AFK, leaderboards, storage | ~38 | ~16 | 1 | 1 |
| Passive abilities (70), mana abilities (8), traits (19), stats (9), damage | ~88 | ~14 | 1 | 0 |
| Commands, permissions, config keys, messages | ~57 | ~26 | ~10 | ~14 |
| Items, loot, rewards, UI, regions, API, user data | ~52 | ~22 | ~24 | ~6 |
| Menus (8) | 1 | 7 | — (Slate features below) | 6 QoL features |

Most `Missing` rows in items/API are **API events for other mods**, not player-visible gameplay.

All 13 XP source types, all 70 passive abilities, all 8 mana abilities, all 19 traits, and all 9 stats exist on Fabric. Remaining work is behavior detail, owner config surface, menus, and the mod API.

## P1 — Player- and owner-visible gameplay gaps

| # | Gap | Paper | Fabric | Status |
|---|---|---|---|---|
| 1 | Level-up sound ignores `leveler.sound.type/category/volume/pitch` | `BukkitLevelManager.java:103-113` | `FabricLevelManager.playLevelUpSound` reads all four (Bukkit enum or registry id) and sends to the leveling player only; it was previously inaudible to them (`Player#playSound` excludes self) | **Done** (config-wiring) |
| 2 | Boss bar `boss_bar.mode` (per-skill bars) and `animate_progress` | `bukkit/ui/BossBarManager.java:61,93,97` | `animate_progress` honored (2-tick fill like Paper); `mode: multi` not ported (default `single` matches Fabric’s one-bar-per-player) | Partial — animate **Done** |
| 3 | Mob loot tables: owner-created `loot/mob.yml` + `mobs:` pool filter | `MobLootHandler.java:52-87`, `MobContextProvider` | `FabricMobLootHandler` + `FabricMobContextProvider` (`mobs` key) | **Done** (loot) ✔ (no default `mob.yml` ships on either side) |
| 4 | Enchantments on loot items | `ItemLootParser.java:9-17` | `FabricItemLootParser` + `FabricLootEnchantments` / `FabricLootItemSupplier` | **Done** (loot) |
| 5 | Sugar Rush extends Speed/Jump Boost from **splash** potions | `AgilityAbilities.java:63-87` | `FabricAgilityAbilities.applySugarRushSplash` from splash hit | **Done** (gameplay) |
| 6 | Bleed kills credit Fighting XP | `EntityLeveler.java:303` | `FabricBleedListener` kill credit + `FabricEntityKillHandler` fallback | **Done** (gameplay) |
| 7 | `source.entity.give_alchemy_on_potion_combat` | `EntityLeveler.java:166` | `ProjectileKillCredit` + `FabricCombatXpHandler` honor option | **Done** (gameplay) |
| 8 | Bone-meal / cauldron-fill metadata (avoid repeat interact XP) | `BlockLeveler.java:112` | `FabricBlockInteractMarks` + bonemeal/cauldron hooks | **Done** (gameplay) |
| 9 | Spawner mark inherited on split/transform (slime split, drowned) | `EntityLeveler.java:273` | `AbstractCubeMob` split + `Mob.convertTo` mixins | **Done** (gameplay) |
| 10 | Double Drop honours silk-touch/loot rules via `LootDropEvent` | `DoubleDropTrait.java:40,104` | `FabricDoubleDrop` whitelist/placed/silk + `FabricLootDropHook` | **Done** (loot) |
| 11 | "Not enough mana" message localized with amounts | `BukkitManaAbilityManager.java:75-81` | `NOT_ENOUGH_MANA` with `{mana}`/`{current_mana}`/`{max_mana}` via ability message channel | **Done** (config-wiring) |
| 12 | Mana ability descriptions fill provider placeholders | `BukkitManaAbilityManager.java:85-91` | `getBaseDescription` applies `FabricManaAbilityDescPlaceholders` | **Done** (config-wiring) |
| 13 | Jobs: XP blocked for unselected skills (`jobs.selection.disable_unselected_xp`) | `jobs/JobsListener.java:23` | `FabricEventHandler.callXpGainEvent` cancels | **Done** (config-wiring) |
| 14 | Jobs: `graniteskills.jobs.limit.<n>` permission cap | `BukkitUser.java:178-181` | `PermissionJobLimits` over LuckPerms grants | **Done** (config-wiring) |
| 15 | `check_block_replace.blocked_worlds` | `BukkitWorldManager` | Loaded by `FabricWorldManager`; placements there are not marked | **Done** (config-wiring) |
| 16 | `modifier.armor.equip_blocked_materials` | `GraniteSkills.java:436` (`ArmorListener`) | Not applicable: Paper uses it to ignore right-clicks on chests/signs when guessing armor equips; Fabric reads armor slots directly | **N/A** |
| 17 | `try_detect_client_language` on join | `PlayerJoinQuit.java:86-93` | `FabricEventHandler.callUserLoadEvent` | **Done** (config-wiring) |
| 18 | `graniteskills.leaderboard.exclude` permission | `BukkitLeaderboardExclusion.java:14-28` | File-only exclusion | Missing |
| 19 | `damage.correct_last_damage` (i-frame fix) | `DamageListener.java:67` | Not ported | Missing |
| 20 | Fleeting ends immediately on heal | `AgilityAbilities.java:222` (`EntityRegainHealthEvent`) | `LivingEntityHealMixin` + 5 s poll backup | **Done** (gameplay) |
| 21 | Recovery applies to custom trait regen | `EnduranceAbilities.java:81` (`CustomRegenEvent`) | Vanilla heal paths only | Partial |
| 22 | Piercing can also roll on hit | `ArcheryAbilities.java:92,179` | Shoot + `FabricDamagePipeline` on arrow hit | **Done** (gameplay) |
| 23 | Lucky Miner on placed ores | `BlockLeveler.java:88` | `FabricBlockBreakHandler` still runs gathering luck on placed mineral ores | **Done** (gameplay) |
| 24 | `allow_harvest` requirement on all harvestables | `RequirementListener` harvest event | Mixin-covered crops only (`FabricHarvestRequirement`) | Partial |
| 25 | Treecapitator skips WorldEdit wand | `Treecapitator#materialMatches` | Omitted (documented) | Partial — likely N/A on Fabric |
| 26 | Menu text in non-English locales | Slate + `messages_*.yml` | Hub rows use `FabricGraniteText` + `MessageProvider` stat lore (`FabricMenuPresentation`) | Partial — deeper Slate/menu strings remain |
| 27 | `leaderboards.update_period` / `update_delay`, `modifier.multiplier.enabled` | — | Read by neither platform | Dead keys (both) |

## P2 — Commands and permissions

| Gap | Paper | Fabric | Status |
|---|---|---|---|
| `/skills jobs add\|remove\|removeall` (+ `graniteskills.command.jobs[.other]`) | `JobsCommand.java:17-103` | none | Missing |
| `/skills skill setlevel\|addlevel\|setall\|reset` | `SkillCommand.java:15-111` | `FabricSkillLevelCommands.skillRoot()` under `/skills`, `/sk`, `/skill`, `/graniteskills`; `skilllevel` kept | **Done** (config-wiring) |
| `/skills help` checks `graniteskills.command.help` | `SkillsRootCommand.java:61-64` | Checks `help` perm | **Done** (config-wiring) |
| `/skills version` update check + `graniteskills.checkupdates` join notice | `SkillsRootCommand.java:329-337`, `PlayerJoinQuit.java:102-105` | Version only | Partial |
| `/skills transfer <uuidFrom> <uuidTo>` | `SkillsRootCommand.java:355-358` | Names + `confirm` | Partial — accept UUIDs too |
| `/skills reload` output | `ReloadExecutor` messages | Plain text | Partial |
| `/skills openmenu <any Slate menu>` | `OpenMenuCommand.java:26-57` | Built-in ids via literals + `openmenu <menu_name> …` | Partial — custom Slate menus N/A |
| Help/description text from messages files | ACF `%desc_*` | Static `en_us.json` | Partial |

Fabric-only commands kept as QoL: `/graniteskills` root, top-level `/multiplier` `/toggle` `/lang` `/claimitems` `/sources` `/backup` `/armor`, `/skills xp view`, `/skilllevel view`, `/skills templates`, `/xpdiag`, `/respawndiag`, `/gsdiag`, extended preset/backup/storage subcommands.

## P3 — Menus (function parity first, classic layout later)

| Menu | Status | What differs on Fabric |
|---|---|---|
| `skills` | Partial | 6×9 hub vs Paper 5-row grid; skill-card YAML `components` (progress bar, jobs line) rendered from Java, not YAML |
| `stats` | Partial | Paged 6×9 list vs Paper 4-row grid |
| `level_progression` | Partial | Snake path (QoL); reward/ability lore only via `granite.format` |
| `stat_info` | Partial | Modifier breakdown from Java, not Paper template blocks |
| `sources` | Partial | Sort/paging in Java; Slate `sorter`/`use_track`/mid-session `reload` absent |
| `abilities` | Partial | Template GUI vs Paper 4-row components |
| `leaderboard` | Partial | Player-head rows (built-in + template); Fabric adds power/average/skill modes |
| `unclaimed_items` | Parity | — |

Slate features with no GraniteLib equivalent yet: YAML `templates`/`components`/`formats`/`options` layout engine, skill-grid `PositionProvider`, `fill` items, `item.modify` visibility rules, mid-session `menu.reload()`, click cooldown, non-6×9 sizes, `nbt`/`potion_data`/`hide_tooltip`/`skull_meta` item parsers, `ApiMenuManager` custom menus, item-registry menu provider. Paper menu YAML is **not** loadable on Fabric (only the `granite:` slice of four menus and `granite/templates/<id>.yml`).

GraniteLib QoL to keep: 6×9 hub with shortcut buttons, snake level path, tooltip/quiet-filler pipeline, user-load guard, action-contract validation, disk-first template overrides, global lore pipeline.

## P4 — Mod API (Fabric equivalents of `api-bukkit`)

Fabric exposes `GraniteSkillsApi` (common) and `FabricSkillsListeners` with three hooks: user load, level-up, XP gain (cancel/amount).

Missing Fabric equivalents: `EntityXpGainEvent`, `DamageXpGainEvent`, `SkillsLoadEvent`, `ManaAbilityActivateEvent`, `ManaAbilityRefreshEvent`, `ManaRegenerateEvent`, `ManaAbilityBlockBreakEvent`, `TerraformBlockBreakEvent`, `LootDropEvent`, item enable/disable/toggle events, `DamageEvent`, `CustomRegenEvent`; `GraniteSkillsBukkit`-style surface (`ItemManager`, `MenuManager`, `LocationManager`/regions). `UserLoadEvent`/`SkillLevelUpEvent`/`XpGainEvent` are Partial (narrower payload).

Several P1 rows (10, 21) depend on the corresponding internal event existing, so P4 items `LootDropEvent` and `CustomRegenEvent` should land with them.

## P5 — Owner configurability for external multi-break mods

Attribution is generic (vanilla `Level.removeBlock` mixin + Fabric break events; no mod-specific code). Owner-tunable today: `check_block_replace.enabled`, per-source `check_replace`, world gates, creative gate, anti-AFK, `/xpdiag`.

Not configurable: `FabricExternalMultiBreak` constants (`MAX_OPERATION_MEMBERS` 512, `CONTINUATION_HANDOFF_BATCH` 256, `AWARD_MEMORY_NANOS` 2 s, `PENDING_TTL_NANOS` 120 s, `SETTLE_INTERVAL_MS` 50, `SETTLE_QUIESCE_MS` 250, `SETTLE_STABLE_NANOS` 750 ms, `ACTIVE_ATTRIBUTION_GUARD_NANOS` 2 s, `SETTLE_MAX_ATTEMPTS` 40, `MAX_TRACKED_ENTRIES` 4096, `CHAIN_TAIL_TTL_NANOS` 30 s), `FabricXpAwardGuard.WINDOW_NANOS` 50 ms, `FabricBlockLevelerHelper.MAX_TALL_SCAN` 384; `FabricMultiBreakLedger` has no enable switch. Mods that clear blocks with `setBlock` (no `removeBlock`, no break events) are not attributed.

Planned: a `multi_break:` config section whose defaults reproduce current behavior, per-mod rules keyed by mod id (`attribution`, `award_xp`, `xp_multiplier`, `notify`, `respect_placed_blocks`), opt-in `setBlock` fallback, `/graniteskills compat` diagnostics, and a small API for mods to declare multi-breaks.

## Resolved / not gaps

- **ProtocolLib:** Paper used it only to pause its action bar when other plugins write there. Fabric does this natively (`FabricActionBarYieldPackets`, configurable via `action_bar.external_overlay_hold_ticks`/`quiet_ticks`). Parity, no dependency needed.
- **Placed-block marking:** `BlockItemBrewingStandOwnerMixin` marks **every** successful player `BlockItem.place`, not only brewing stands (name is historical). ✔
- **Smithing table XP:** not a source type on either platform.
- **Sidebar HUD, external action-bar yield, falling-block placed tracking, offline Aura data stripping:** Fabric-only additions.
- **Paper `Uninstaller`:** Paper-only maintenance helper; not needed for Fabric parity.
