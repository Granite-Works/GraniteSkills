# Sidebar readied row hidden during ability raise message

## Problem
After successful mana-ability readiness, the sidebar did not show the **Readied · Ns** row until activation (e.g. Lightning Blade, Speed Mine). Disposable `sidebar-ability-lifecycle-probe` saw gameplay ready state but no wire packet with "Readied".

## Root cause
`FabricAbilityManager.sendAbilityMessage` → `ActionBarManager.sendAbilityActionBar` → `setPaused` (750 ms). The idle sidebar loop treated `isPaused` like XP gain and **hid the entire Granite sidebar**, including generic mana-ability lifecycle rows, for the raise/lower action-bar overlay window.

## Fix
- While paused, keep pushing the sidebar when `SidebarManaAbilityRows.buildRows` is non-empty (brief action-bar overlay can coexist with sidebar ability rows; HP/mana on sidebar unchanged).
- `ManaAbilityLifecycle.markReady(..., user, plugin)` and `refreshIdleSidebar` / `requestIdlePrompt` schedule an immediate idle refresh so readiness appears without waiting for the periodic timer.
- `FabricTimerCountdown` refreshes when the ready window expires without use.

## Verify
- `sidebar-ability-lifecycle-probe` (Speed Mine gameplay path): readied + styles, active, cooldown, Smart hold, Off.
- Manual: ready Lightning Blade, confirm readied countdown before first hit.