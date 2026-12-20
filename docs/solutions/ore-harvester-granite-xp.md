# Ore Harvester → Granite vein XP (26.3)

## Production config (read-only)

- **Lifecycle server:** `config/serilum/oreharvester.json` → `triggerBlockBreakEventPerHarvestedOre.value` **true**, `oreHarvestWithoutSneak` **false** (sneak required).
- **Pack backup** (`oreharvester.json5` on 1.21.7): does not list `triggerBlockBreakEventPerHarvestedOre`; treat as **version-specific default** — verify after upgrade to 26.3.0-2.2.

## Event path (verified from jars)

Ore Harvester 26.3.0-2.2 (`ConfigHandler.triggerBlockBreakEventPerHarvestedOre`, default **true**), when harvesting, calls Collective `EventTriggerHelper`, implemented on Fabric by `com.natamus.collective.fabric.services.FabricEventTriggerHelper`:

1. `triggerBlockBreakEvent` → `PlayerBlockBreakEvents.BEFORE` (returns false → `CANCELED`)
2. break ore in vein
3. `triggerAfterBlockBreakEvent` → `PlayerBlockBreakEvents.AFTER`

Loaded lifecycle value: `config/serilum/oreharvester.json` → `triggerBlockBreakEventPerHarvestedOre.value` **true**, `oreHarvestWithoutSneak` **false** (sneak required).

Granite registers `FabricBlockBreakHandler` on those events; `onPlayerBlockBroken` marks attribution; `onAwardedBreak` opens multi-break settle **only when ≥2 adjacent ores were snapshotted in BEFORE**. With per-ore AFTER, each ore is primarily awarded on its own AFTER; settle dedupes via `markBreakAwarded` / guard.

**Requirement for skill mods:** keep `triggerBlockBreakEventPerHarvestedOre` **enabled** on production. If disabled, only the first broken block hits Fabric break events unless Granite’s attributed multi-break settle still applies.

## Verification (disposable server, sneak + diamond pick)

| Probe | Mode | Result (2.3.249) |
|-------|------|------------------|
| `ore-harvester-vein-probe` | Per-block `destroyBlock` loop (**not** OH vein activation) | PASS — 7.2 XP / 4 natural |
| `ore-harvester-activation-probe` | OH harvest loop via sneaking survival `destroyBlock` on origin | PASS — 4 natural @ 1.8 = 7.2; 5 `AFTER` events; placed ore broken by OH but **0 extra XP** (`placedGraniteXpRejected=true`) |
| `ore-harvester-adjacent-probe` | Two players, isolated 3-ore veins (100-block gap) | PASS — 5.4 XP each |
| `ore-harvester-nearby-probe` | Two players, 4-block gap, per-player AFTER map | PASS — 5.4 XP each, no cross-award |
| `ore-harvester-variety-probe` | Copper (3.5×3) + deepslate iron (2.2×3) veins | PASS |
| `ore-harvester-partial-probe` | Isolated single ore (no vein) | PASS — 1.8 XP, 1 AFTER |
| `ore-harvester-interrupted-probe` | 5-ore vein; `PlayerBlockBreakEvents.BEFORE` returns false after 2nd ore (configured interrupt) | PASS — 2 broken, 3 remain, 3.6 XP, 2 AFTER |
| `ore-harvester-cancel-probe` | Fabric BEFORE cancel on one vein block | PASS — 3.6 XP, cancelled ore intact |

Probes record **`afterCallbackTotal`** vs **`uniqueAfterPositions`** where applicable.

**Pending (client):** Java/Bedrock sneak visual acceptance only.