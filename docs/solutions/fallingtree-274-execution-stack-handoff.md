# FallingTree 256→500 attribution — execution stack handoff (2026-11-22)

## Problem
Compact owner fixtures (499/500 logs) attributed only **256** unique positions after proactive batch handoff. Vein notification showed ~half of stored progress.

## Root cause
1. `handoffToContinuationBatch` called `openContinuationBatch` (`beginExecution` new frame) **before** `endExecution` on the prior batch.
2. `endExecution` popped the stack until it found the old key, **removing the new continuation frame** first — post-handoff `removeBlock` events had no execution context.
3. Vein notifications fired on the first closed batch instead of forwarding to the terminal batch.
4. Continuation batches reused handoff position as `originPosId`, so settle skipped one eligible `removeBlock` log (`origin_handled_on_after`).

## Fix (GraniteSkills 2.3.274 WIP — not MAIN)
- `FabricPlayerMultiBreakContext.endExecution`: remove only frames matching the operation key (no pop-until-match).
- Handoff order: `endExecution` prior batch, then `openContinuationBatch`.
- Handoff anchor: current break `pos`/`state`, not column-above heuristic.
- `chainBreakOriginPosId`: only batch 0 skips settle on the player `destroyBlock` origin.
- Chain vein notification: defer and `forwardPendingNotification` to later `chainId` batches.

## Verify
```powershell
Copy-Item F:\FabricAuraSkills\fabricauraskills\fabric\build\libs\GraniteSkills-2.3.274.jar F:\gs-lifecycle-server\mods\
Remove-Item F:\gs-lifecycle-server\world -Recurse -Force -ErrorAction SilentlyContinue
& F:\gs-lifecycle-server\scripts\run-probe.ps1 -ProbeDir falling-tree-xp-probe-src -Class dev.granite.probe.FallingTreeXpProbe -ServerRoot F:\gs-lifecycle-server -TimeoutSec 420
```

**Result:** `PASS` — `attributedUniqueBelow=499`, `attributedUniqueAtLimit=500`, `handoffBelow=1`, `handoffAtLimit=1`, vein/progress/ledger reconciled; 501 ABORT semantics unchanged.

**WIP SHA-256:** `BA4CC1E67D3337D8BE1C4ED70A8DEC30CC39F52CF71585C82303697360A465C1`

MAIN production remains **2.3.270** until owner promotion.