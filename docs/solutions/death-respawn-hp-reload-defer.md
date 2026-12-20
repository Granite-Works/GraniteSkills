# HP trait reload deferred one tick after respawn fix attempt

## Problem

After routing `FabricHpTrait.reload` through `scheduler.executeSync` (to resolve live `ServerPlayer` by UUID), disposable `join-refresh-probe` regressed from PASS (2.3.247) to FAIL (2.3.266+): max health stayed **20** instead of **24**.

## Root cause

`FabricScheduler.executeSync` calls `MinecraftServer.execute()`, which queues work for a later server tick. `reloadAllTraits` during respawn/rebind in the **same tick** did not apply the HP modifier before probes halted or before clients saw stale attributes.

## Fix

- If `server.isSameThread()`, run `setHealth(livePlayer, user)` immediately.
- `FabricPlayerEntityRefs.livePlayer` falls back to the bound `FabricUser` entity when the player is not in `PlayerList` (probes) or during edge timing.

## Verify

```powershell
& F:\gs-lifecycle-server\scripts\run-matrix.ps1 -Only join-refresh-probe-src,death-respawn-probe-src -ServerRoot F:\gs-lifecycle-server
```

Both probes should report PASS with `24.0` max health.