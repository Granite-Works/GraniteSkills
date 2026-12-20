# FallingTree owner config — acceptance vs stress (Apex MAIN 2.3.274)

## Owner FallingTree settings

| Setting | Value | Meaning (FallingTree mod copy) |
|---------|-------|-------------------------------|
| `maxScanSize` | **500** | Max **blocks scanned** during tree detection. If discovery would exceed this, the tree is **not cut** (`TREE_TOO_BIG_SCAN`). |
| `maxSize` | **500** | Max **logs** in the detected tree. If log count exceeds this, `maxSizeAction` applies (`TREE_TOO_BIG_BREAK` with ABORT). |
| `minSize` | **0** | Minimum logs required to qualify as a tree. |
| `maxSizeAction` | **ABORT** | No multi-log chop when over `maxSize` (distinct from CUT/partial). |

**Do not conflate:** scan size counts blocks visited in detection; tree size counts **logs** in the built tree model. Granite eligibility is a third layer (`FabricExternalMultiBreak`, 512-member resource bound, half-batch handoff at 256).

## Acceptance (release gate)

Disposable probe `falling-tree-xp-probe` with **owner config enforced** (no probe override to 530/TRUNCATE):

1. **Below limit** — phases 64 / 80 (single chop, exact-once attribution and XP reconciliation).
2. **At limit** — **500** vertical `jungle_log` column, one `destroyBlock` on base (FallingTree instantaneous). Require `attributedUniqueAtLimit==500`, `awardedAtLimit==499`, ledger + origin + vein within `TIGHT_EPS`, `logsRemainingAtLimit==0`.
3. **Above limit** — **501** logs at separate trunk. Expect FallingTree **ABORT** / scan rejection: **`logsRemainingAbove==500`** (only initiating break), **`attributedUniqueAbove<=1`**, XP only for blocks actually broken (origin + ledger checks).

**`passAtLimit` + `passAboveLimit` + `passCore` ⇒ probe PASS.**  
256 attributions on an allowed 500-log chop remains a **defect** in supported range.

## Synthetic stress (non-blocking)

**530** tick-paced column at `TRUNK_STRESS_SYNTHETIC` is **not** an owner-supported FallingTree operation when `maxScanSize/maxSize=500` and ABORT. Probe reports `stressAttributedUnique`, `stressHandoff`, `stressLogsRemaining`, and `passStressSynthetic` for diagnostics **only** — does **not** affect PASS/FAIL.

## Probe fixtures

Compact **dark oak** 10×10×5 cuboids at y=64 (see `fallingtree-compact-dark-oak-boundary-fixtures.md`). Minimal two-block leaf canopy; placement verified before chop.

## Verify

```powershell
# WIP jar on gs-lifecycle-server mods only — MAIN remains 2.3.270
& F:\gs-lifecycle-server\scripts\run-probe.ps1 `
  -ProbeDir falling-tree-xp-probe-src `
  -Class dev.granite.probe.FallingTreeXpProbe `
  -ServerRoot F:\gs-lifecycle-server `
  -TimeoutSec 480
```

Config mirror: `F:\gs-lifecycle-server\config\fallingtree.json` and `run-matrix.ps1` prepare hook (no TRUNCATE / 530 overrides).