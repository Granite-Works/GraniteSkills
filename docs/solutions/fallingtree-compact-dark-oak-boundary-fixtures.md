# Compact dark-oak boundary fixtures (FallingTree owner limits)

## Geometry (all within ≤7 blocks tall)

| Fixture | Logs | Shape |
|---------|------|--------|
| Below | **499** | 10×10×5 `dark_oak_log` cuboid minus outer top corner `(9,4,9)` |
| At | **500** | Full 10×10×5 cuboid |
| Above | **501** | Full cuboid + one face-connected log at `(10,4,5)` (+X) |

**Canopy:** two `dark_oak_leaves` at `(4,5,4)` and `(5,5,5)` above the log crown (total fixture height 6). Required for FallingTree `minimumLeavesAroundRequired` without inflating scan beyond logs-only count assumptions.

**Eligibility:** every log uses `FabricPlacedBlocks.clear` after placement — natural break eligibility, not player-placed.

## Owner FallingTree config

`maxScanSize=500`, `minSize=0`, `maxSize=500`, `maxSizeAction=ABORT`.

**Scan vs log count (mod tooltips):**
- `maxScanSize` caps **blocks scanned** during detection; scan can include leaves/adjacency — not the same as log count.
- `maxSize` caps **log count**; over limit → `maxSizeAction`.

Probe records `ftBehaviorBelow|At|Above` from post-chop log readback to separate full chop vs scan/log abort vs partial chop.

## Probe acceptance (release gate)

`PASS` = `passCore` + `passBelow` (499) + `passAtLimit` (500) + `passAboveLimit` (501 ABORT semantics).

Tall-column / 530 synthetic stress removed. MAIN production jar unchanged (2.3.270).

## If FallingTree rejects the cuboid

Probe fails placement/readback (`fixtureValidity`) before Granite reconciliation. Next step: implement a **branching tree ≤7 blocks** that the mod recognizes (`WHOLE_TREE` + leaves), then re-run — do not bypass recognition rules.