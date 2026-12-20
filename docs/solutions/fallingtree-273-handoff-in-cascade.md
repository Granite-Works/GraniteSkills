# FallingTree bound handoff inside single-tick cascade (2026-11-22)

## Problem
Bound probe (`530` vertical logs) attributes only `256` unique positions; `progressDeltaBound`, `veinBound`, and ledger stay short of `expectedBound`; `handoffBound` stayed `0` on 2.3.272.

## Root cause (evidence)
1. First `destroyBlock` at column base can remove the whole column in one server tick while Granite records at most `256` attributions on the first operation (`CONTINUATION_HANDOFF_BATCH`).
2. Further probe ticks call `destroyBlock` on **air** (no `BEFORE` / no ledger activity) — not a missing tally on the remaining solid blocks.
3. `preparePreBreakSnapshot` returned early when `chainTailAppliesNear` was true even if `tryContinueChain` failed, so no fallback snapshot at `y+1`.
4. Proactive batch handoff must fire on the 256th attributed block **during** the cascade; post-cascade manual breaks never see solid logs.

## Fixes in 2.3.273 (WIP, not MAIN)
- Column scan for `columnContinuesAbove` (air gaps); guard scoped to `>= CONTINUATION_HANDOFF_BATCH` so overlap trees still finalize.
- Unconditional proactive `handoffToContinuationBatch` after the 256th attribution (same tick).
- Handoff trigger uses `attributedBreakIds` or `members` size; `endExecution` on old batch; pending vein notification carried on handoff.
- `preparePreBreakSnapshot` only returns after successful `tryContinueChain`; `rememberRemovalState` on `BEFORE` break; `onPlayerBlockBroken` resolves air via removal peek.
- Minimal `attributingPlayerFromChainTail` + mixin fallback for `removeBlock` after execution stack clears.
- Probe `passBound`: exact `530/530/529` counts and independent `TIGHT_EPS` on progress / vein / ledger+origin.

## Verify
```powershell
Copy-Item F:\FabricAuraSkills\fabricauraskills\fabric\build\libs\GraniteSkills-2.3.273.jar F:\gs-lifecycle-server\mods\
& F:\gs-lifecycle-server\scripts\run-probe.ps1 -ProbeDir falling-tree-xp-probe-src -Class dev.granite.probe.FallingTreeXpProbe -ServerRoot F:\gs-lifecycle-server -TimeoutSec 420
```

## Status (superseded by 2.3.274)
Resolved in **2.3.274** — see `fallingtree-274-execution-stack-handoff.md`. Compact fixture probe **PASS** (`attributedUniqueBelow=499`, `attributedUniqueAtLimit=500`).