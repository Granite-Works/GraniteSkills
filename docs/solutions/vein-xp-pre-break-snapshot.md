# Vein / multi-break XP

**Problem:** Vein tools awarded one block of skill XP; compensation also risked awarding on ambient removals or another player’s breaks.

**Root cause (2.3.248):** Neighbour snapshot ran too late; settle treated “block gone” as proof of player mining.

**Fix (2.3.249):** `BEFORE` snapshot with per-position `wasPlaced`. Settle awards only positions recorded in `onPlayerBlockBroken` during the operation window. Placed skips are terminal across retries. Adjacent-only BFS skipped for solitary breaks. Bounded `PENDING`/`AWARDED`/`OPERATIONS` purge.

**Verify:** `xp-multiblock-probe`, `xp-multiblock-placed-retry-probe`, `ore-harvester-vein-probe` (per-block destroy, not sneak OH). Compare stored skill XP on production with Ore Harvester sneak veins (client pending).