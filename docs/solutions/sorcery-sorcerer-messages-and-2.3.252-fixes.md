# Sorcery menu keys, vein boss bar, mana cooldown, ability tooltips (2.3.252)

## Sorcerer ability localization

**Problem:** Sorcery abilities menu showed raw keys `abilities.sorcerer.name` / `.desc`.

**Root cause:** Bundled `messages_en.yml` had no `abilities.sorcerer` block; custom ability ids already use key `sorcerer` (`graniteskills/sorcerer`).

**Fix:** Add `abilities.sorcerer` messages; `MessageUpdates.ABILITIES_SORCERER` (v39) merges on upgraded installs; `MessageProvider` uses `getId().getKey()` for all abilities (not `toString()` with namespace).

**Verify:** `/sorcery` → abilities row shows **Sorcerer** and XP multiplier description; `/skills reload` on server with old messages file picks up new block.

## Mana ability cooldown (120s default)

**Problem:** Owner wants **120 seconds** between mana ability activations (not mana regen).

**Superseded for reuse cooldowns by 2.3.254** — see `docs/solutions/mana-cooldown-120-cap.md` (cap after scaling). The flat `cooldown_per_level: 0` change in 2.3.253 must not be kept on production servers; restore scaling and rely on the code cap.

**Existing Fabric server (preserve other keys):** `config/graniteskills/mana_abilities.yml` — for each 120s ability set `base_cooldown: 120` and `cooldown_per_level: 0`; leave sharp_hook / charged_shot unchanged unless intended.

**Verify:** Activate mana ability → immediate reuse blocked → reuse after 120s; HUD/menu cooldown text matches enforcement.

## Vein-mining boss bar XP

**Problem:** XP totals in progression were correct but boss bar showed only the first block in a vein.

**Fix (2.3.253):** Operation opens at vein snapshot (`preparePreBreakSnapshot`); every block in `snapIds` uses `addXpWithoutNotification` + shared `pendingNotification` (normal `PlayerBlockBreakEvents.AFTER` and settle). One `sendXpGainNotification` after settle. Probe: `vein-xp-notification-probe`.

**Verify:** Mine full vein → boss bar gain equals menu delta for that operation; single notification.

## Ability tooltip layout

**Problem:** Long single-line descriptions (MiniMessage upgrade arrows); duplicate **Level: I** in template menu (`ability_status` + `ability_unlock_level`).

**Fix:** `FabricMenuLoreComponentWrap` (Adventure component lines preserve styles across wraps); template `passiveUnlockLine` empty when unlocked (level only in `ability_status`).

**Verify:** Lucky Table / Bleed lore wraps ~42 visible chars; level shown once; test GUI scale 2–4.