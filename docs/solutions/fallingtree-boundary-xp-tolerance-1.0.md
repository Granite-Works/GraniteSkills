# Boundary probe: ledger ↔ progress tolerance (≤1.0)

## What is gated strictly (no float slack)

On `falling-tree-xp-probe` compact fixtures (owner `maxScanSize=500`, `maxSize=500`, `ABORT`):

| Check | Requirement |
|-------|----------------|
| Attribution | `attributedUniqueBelow == 499`, `attributedUniqueAtLimit == 500` (exact integers) |
| Settle awards | `awardedBelow == 498`, `awardedAtLimit == 499` (origin on `PlayerBlockBreakEvents.AFTER`) |
| Capacity | `capacityRejected* == 0` |
| Vein vs progress | `|vein − progressDelta| ≤ 0.05` (`TIGHT_EPS`) |
| Above limit | `attributedUniqueAbove ≤ 1`, FallingTree ABORT semantics |

A single missing **eligible** log (~8.8 XP at test multiplier) would fail attribution or award **integer** gates first.

## Where ≤1.0 applies

`passBelow` includes:

`Math.abs(progressDeltaBelow − (ledgerBelow + originExpectedBelow)) ≤ 1.0`

(`pass64` uses the same **1.0** ledger–progress slack for a 64-log column.)

This is **not** applied to attributed counts, vein notification, or `|progressDelta − expectedBelow|` when BFS simulation is diagnostic only.

## Why 1.0 exists

`progressDeltaBelow` is **total stored progress** (skill bar + crossed level thresholds). `ledgerBelow + originExpectedBelow` sums per-block settle lines plus **frozen** origin expectation at break time. Over hundreds of awards, tiny floating-point drift and threshold bookkeeping can differ by sub-point amounts without any block missing.

At ~4360 total boundary XP, **1.0 is ≈0.023%** of the run.

## Why 1.0 cannot hide a missing block

- One dark oak log in this probe ≈ **8.8 XP** (`TIGHT_EPS` vein check would also fail if vein were ~8.8 short).
- Integer gates require **498** unique settle positions + origin; **497** fails before the ledger slack is consulted.
- Slack compares **aggregates**, not “within 1 XP per block”.

## Promotion note

MAIN remains **2.3.270** until owner installs **2.3.274** deliberately. WIP SHA-256: see `fallingtree-274-execution-stack-handoff.md` / candidate `artifact.txt`.