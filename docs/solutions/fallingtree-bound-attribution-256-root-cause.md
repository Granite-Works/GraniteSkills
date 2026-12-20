# FallingTree bound probe: why attribution stops at 256

## Symptom

`falling-tree-xp-probe` phase 7 (530-log column, 1 break/tick): `attributedUniqueBound=256`, `handoffBound=0`, `passBound=false`, while `logsRemainingBound=0` and progress ≈ 4188/4664.

**Not** a raised `MAX_OPERATION_MEMBERS` cap (still **512**). The stall is **half-batch size** (`512 / 2 = 256`) interacting with lifecycle bugs.

## Root cause (evidence-backed)

1. **Single operation grows to 256 attributed positions** (y=64…319) in one `Operation` keyed at the column origin (`240, 64, 96`).

2. **Settle treats the batch as “fully settled”** after neighbour awards are **deduped** (`alreadyAwarded` from the normal `PlayerBlockBreakEvents.AFTER` immediate XP path). `multi_break_window` logs `removed_count=0`, `snapshot_count=256`, then **`finishExecution` + `OPERATIONS.remove`**.

3. **Block 257+ (`removeBlock` mixin path)** must re-attribute via:
   - open execution frame + `tryAttributeRemoval`, or
   - `findAttributingPlayerForRemoval`, or
   - **chain-tail continuation** (`CHAIN_TAILS` → new batch).

   After step 2, **no batch handoff runs** (`handoffBound=0`), and **continuation resolution returns null** for the probe’s steady 1-block-per-tick column (stale execution stack pinned to origin op key; chain open not wired before mixin gate).

4. **Probe ledger:** exactly **256** `attributed` lines, last Y **319**; no `handoff` rows; later settle lines show `deduped` for high Y without matching new attributions.

## 2.3.272 WIP mitigations (partial)

| Change | Intent |
|--------|--------|
| `CONTINUATION_HANDOFF_BATCH = MAX_OPERATION_MEMBERS / 2` | Planned bounded handoff (not a higher cap) |
| `recordChainTail` on each attribution + column `columnContinuesAbove` settle guard | Keep batch alive while column still has logs |
| `resolveOperationForAttribution` / chain-tail mixin fallback | Open continuation after prior batch closes |
| `FabricBlockBreakHandler` passes break `state` into `onPlayerBlockBroken` | Fix air-state early return on AFTER path |
| Stale execution-frame cleanup in `attributingPlayer` | Unpin dead origin op from FallingTree stack |

**Disposable result (2.3.272):** `passCore=true`, **`passBound` still false** (`attributedUniqueBound=256`). Further work: prove handoff ledger lines and ≥525 unique attributions before packaging.

## Regression guard

`trait-regen-death-probe` and `death-respawn-probe` **PASS** on 2.3.272 jar (death regen guards unchanged on MAIN **2.3.270**).

JAR: `GraniteSkills-2.3.272.jar` SHA-256 `42F11E309861B3F7836EECD0835D23A96B253F79EE2C46DBE95952403D765FE2`.