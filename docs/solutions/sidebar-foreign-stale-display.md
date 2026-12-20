# Per-player sidebar display ownership

## Observed

Granite sidebar lines use per-player objectives and connection-scoped packets. Another mod may own the client `SIDEBAR` slot without registering objectives on the global server scoreboard.

## Mechanism

`FabricSidebarDisplayTracker` records `GRANITE` vs `FOREIGN` from outgoing `ClientboundSetDisplayObjectivePacket` for `DisplaySlot.SIDEBAR`. Granite binds the display slot only when the tracker is not `FOREIGN`. Join/load calls `drop()` to clear stale **connection** state; toggles do not force reclaim.

## Fix (2.3.262)

Removed `grantGraniteDisplay` and the global-scoreboard “missing objective ⇒ reclaim” heuristic (2.3.261). Foreign sidebar protection from 2.3.259 is preserved.

## Verify

- `sidebar-foreign-display-probe`: foreign HUD remains when Granite refreshes lines.
- `sidebar-ability-lifecycle-probe` / format / layout / toggle / abtoggle: Granite-owned display paths.

Synthetic stale-`FOREIGN` probes are **not** proof of the owner’s missing-sidebar report unless reproduced under matching connection/profile conditions.