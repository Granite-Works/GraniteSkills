# FallingTree multi-break — settle completeness (2.3.266)

## Problem

2.3.265 disposable runs showed incomplete neighbour awards (e.g. 55/63), vein notification below total progress, and probe `PASS` gates that masked `FAIL`.

## Root causes

1. **`OPERATIONS` purge at 5s** removed in-flight ops on tall trees.
2. **Premature finalize** while FallingTree was still attributing breaks (partial `multi_break_window`).
3. **Per-block snapshot ops** — each log could open a new operation without `findOpenClusterOperation`.
4. **Duplicate attribution** — mixin and break handler both called `onPlayerBlockBroken`, doubling ledger lines.

## Fix (2.3.266)

- Extend pending TTL; do not purge open or unsent-notification operations.
- Finalize only when every attributed position is terminal, attributions are stable, and quiescence elapsed.
- Reuse one open cluster operation per player/dimension/block type when positions stay connected.
- Deduplicate `attributedBreakIds` and log `operation_capacity_rejected` when `members.size() >= 512`.
- Send one aggregated notification per operation (`notificationSent`).

## Verify

`tools/run_targeted_verification_266.ps1` — read `falling-tree-xp-probe-result.txt`:

- **Core:** `passCore=true` — 64-tree `awardedPositions64=63`, `attributedUnique64=64`, `vein64` matches `progressDelta64`; 80-tree; placed fixture (6 settle + 1 reject + origin); overlap cross-award 0.
- **Bound (OPEN on disposable):** `passBound=false` — manual 530-column phase does not yet produce ≥18 `capacity` ledger lines; needs follow-up so a single operation grows past 512 before finalize.

## 512 resource bound (product)

When an operation reaches 512 tracked positions, further attributable breaks log `capacity` / `operation_capacity_rejected` in `multi-break-ledger.csv` (when ledger enabled). Awards are not silently dropped without a ledger row.