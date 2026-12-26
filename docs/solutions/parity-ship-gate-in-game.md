# Parity ship gate: in-game before push

**Problem:** Fabric parity batches relied on unit tests + CI; gameplay paths (loot tables, traits, silk touch, config reload) can still diverge from Paper without a live server.

**Policy:** For each parity PR batch:

1. Local Gradle + checkstyle (fabric-only or full per scope).
2. Dedicated-server checklist from `fabric/PARITY_IN_GAME_<batch>.md`.
3. Push only after checklist PASS is recorded (text file or ledger line).
4. Merge only after GitHub CI green.

**Loot batch:** `fabric/PARITY_IN_GAME_LOOT.md`.

**Verify:** Repeat failing scenario on Paper reference server when a check fails, fix, re-run checklist.