# Parity execution (owner-approved, Dec 2026)

Delivery: **one branch + PR per batch**, merge after CI green **and** in-game checks for that batch are PASS. **Out of scope:** leaderboard exclude permission, third-party hooks (Vault/PAPI/WorldGuard), jobs until owner enables them in config.

## Ship gate (every batch)

Do **not** push parity branches until all of the following are done:

1. **Automated** — `.\gradlew.bat checkstyleMain checkstyleTest -PfabricOnly=true :fabric:build` (or full `./gradlew build` with GraniteLib when touching Bukkit/common integration).
2. **In-game** — Run the batch checklist on a dedicated server with the built `GraniteSkills-*.jar`; log PASS/FAIL (see `fabric/PARITY_IN_GAME_*.md` per batch).
3. **Push** — Only after (1) and (2) are green.
4. **Merge** — Only after GitHub **checkstyle** + **build** workflows are green on the PR.

Loot checklist: [`PARITY_IN_GAME_LOOT.md`](PARITY_IN_GAME_LOOT.md).

## Done

| Batch | PR | Notes |
|---|---|---|
| Matrix + ProtocolLib clarification | — | `PARITY_MATRIX.md` |
| Config-wiring | #9 | Sound, jobs config, mana messages, commands |
| Gameplay | #10 | Sugar Rush splash, bleed kills, block marks, spawner inherit, Piercing/Fleeting/Lucky Miner, alchemy potion config |
| Boss bar animate | #11 | `animate_progress` only; not `mode: multi` |
| Loot | — | `loot/mob.yml` + `mobs:` filter, enchant rolls, Double Drop + `FabricLootDropHook` |

## Queued (in order)

1. **Menus (function)** — Same actions/info as Paper in skills/stats/sources/abilities/leaderboard/progression; keep GraniteLib QoL layout.
2. **API events** — Fabric listener surface for damage/entity XP, mana abilities, loot, items, `CustomRegenEvent` (unblocks Recovery parity).
3. **multi_break** — `multi_break:` config + compat diagnostics; defaults preserve current behavior.
4. **Classic menus (optional)** — Paper YAML/Slate layer on top of GraniteLib after function parity.

## Fold in when touching nearby code

- `/skills jobs …` commands (only if jobs enabled).
- `/skills transfer` UUID args, reload messages, update checker (lower priority).
- `damage.correct_last_damage`, `allow_harvest` breadth, Recovery + custom regen (with API batch).