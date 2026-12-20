# Death interrupted by Fabric trait health regen

## Problem

On MAIN, death/respawn broke after installing 2.3.269; diagnostics showed regen starting at tick 4040 with no `PlayerList.respawn`.

## Root cause

`FabricHealthRegenTraits.tickPlayer` ran every 20 server ticks via `setHealth()` without checking death state. Healing `0 → 0.26` immediately after fatal fall damage cleared `deadOrDying` without completing vanilla respawn → ghost player (`removed=true`, `alive=false`).

## Fix

2.3.270: skip tick/heal when `!isAlive()`, `isDeadOrDying()`, or `health <= 0`.

## Verify

- `trait-regen-death-probe` PASS (bonus 0.26, living +0.26, zero-health unchanged)
- `death-respawn-probe` PASS on 2.3.270
- MAIN Deskount PASS 2026-11-22 — `gs-lifecycle-server/evidence/MAIN-success-270-analysis/`