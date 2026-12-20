# FallingTree (mod id `fallingtree`) foraging XP

## Observed

FallingTree removes connected logs via `ServerLevel.removeBlock` without per-block Fabric `PlayerBlockBreakEvents.AFTER` for each log.

## Mechanism

`FabricExternalMultiBreak` still snapshots eligible connected blocks before the origin break, dedupes awards, and aggregates notifications. Attribution comes only from:

- Fabric `PlayerBlockBreakEvents.AFTER` for the breaking player, and
- `LevelMultiBreakAttributionMixin` (`removeBlock` + air `setBlock`) while a `FabricPlayerMultiBreakContext` frame is active for that player and an operation covers the position.

Settle does **not** infer attribution from origin flags or missing blocks alone. Cluster membership grows only from **attributable successful breaks** (connected, same block type) up to **512** tracked positions per operation (anti-abuse resource bound, not a tree-height cap). Initial prepare registers the origin only.

Execution attribution uses `FabricPlayerMultiBreakContext` push/pop per operation; `executionOpen` ends in settle `finally`. Removals must match cluster block type and adjacency; lingering snapshot membership without an open execution does not qualify.

## Fix (2.3.262)

Removed `originPlayerAttributed` inheritance. Added thread-local `FabricPlayerMultiBreakContext` + `LevelMultiBreakAttributionMixin`.

## Probe reconciliation (2.3.264)

Headless servers advance ticks faster than wall clock. The probe waits until `FabricExternalMultiBreak.hasActiveOperations` is false before reading outcomes.

Do **not** assert `getSkillXp` delta against `perLogBase * 64`: large trees trigger `checkLevelUp`, which moves XP from the skill bar into levels. Ground truth is:

- `multi-break-ledger.csv` sum of settle `awarded` XP (63 neighbours; origin on `AFTER`),
- plus `lastVeinNotificationXp` (origin batch + settle batch),
- and XPDIAG `xp_awarded_blocks` / `snapshot_count`.

## Verify

- `falling-tree-xp-probe` with real `FallingTree-26.3-25.jar` (mod version **25**): 64 jungle logs, placed-log exclusion, second-player tree isolation.
- `ore-harvester-vein-probe` unchanged.
- `xp-multiblock-probe` for generic multi-break attribution rules.