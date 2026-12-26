# Parity execution (owner-approved, Dec 2026)

Delivery: **one branch + PR per batch**, merge after CI green. **Out of scope:** leaderboard exclude permission, third-party hooks (Vault/PAPI/WorldGuard), jobs until owner enables them in config.

## Done

| Batch | PR | Notes |
|---|---|---|
| Matrix + ProtocolLib clarification | — | `PARITY_MATRIX.md` |
| Config-wiring | #9 | Sound, jobs config, mana messages, commands |
| Gameplay | #10 | Sugar Rush splash, bleed kills, block marks, spawner inherit, Piercing/Fleeting/Lucky Miner, alchemy potion config |
| Boss bar animate | #11 | `animate_progress` only; not `mode: multi` |

## Queued (in order)

1. **Loot** — `loot/mob.yml` + mob filter, enchanted loot items, Double Drop + silk/loot rules, internal `LootDropEvent` hook for Fabric.
2. **Menus (function)** — Same actions/info as Paper in skills/stats/sources/abilities/leaderboard/progression; keep GraniteLib QoL layout.
3. **API events** — Fabric listener surface for damage/entity XP, mana abilities, loot, items, `CustomRegenEvent` (unblocks Recovery parity).
4. **multi_break** — `multi_break:` config + compat diagnostics; defaults preserve current behavior.
5. **Classic menus (optional)** — Paper YAML/Slate layer on top of GraniteLib after function parity.

## Fold in when touching nearby code

- `/skills jobs …` commands (only if jobs enabled).
- `/skills transfer` UUID args, reload messages, update checker (lower priority).
- `damage.correct_last_damage`, `allow_harvest` breadth, Recovery + custom regen (with API batch).