# MAIN controlled test — GraniteSkills 2.3.269 (prepared 2026-11-22)

**Scope:** Single-jar trial on owner **MAIN** only. Does **not** prove historical root cause. Disposable 260/269 parity tests do **not** reproduce MAIN’s player-specific failure.

**FallingTree / sidebar:** Still **open** on the candidate branch. A successful respawn test does **not** close whole-product completion.

---

## Frozen artifacts (verified bytes)

| Role | File on prep machine | SHA-256 |
|------|----------------------|---------|
| **Install this** | `F:\gs-lifecycle-server\profiles\main-controlled-test-269\jars\GraniteSkills-2.3.269.jar` | `A1173AC97A2FA23B7AEA423DC50B7372D94B5112EE59285FC556CCD794079F8C` |
| **Rollback** | `...\rollback\GraniteSkills-2.3.260-MAIN-baseline.jar` | `C3A33E264A785A49028E8864B28CAB3E9FE8798D6E52B556B231E2F7FCE18BD3` |

Same SHA as owner **keepInventory=true** pass: `gs-lifecycle-server/evidence/comparison-keepInventory-true/269-2026-11-22_2125/mod-jars-sha256.txt`.

**Do not use** earlier probe-only builds with SHA `2EAF673B…` — superseded before owner testing.

Upload **`GraniteSkills-2.3.269.jar`** only. Keep **`granitelib-fabric-0.2.0-alpha.23.jar`** and all other mods unchanged.

---

## What changed vs MAIN’s 2.3.260 (summary)

**Respawn / lifecycle (candidate fixes + diagnostics)**

- `handlePlayerReplaced`: drop sidebar/display UUID bindings, clear multibreak player state, refresh online user + traits on the **new** entity.
- `FabricPlayerEntityRefs.livePlayer`: resolve live `ServerPlayer` during respawn edge timing.
- `FabricHpTrait.reload`: apply HP on server thread when already on it (fixes deferred reload regression).
- `FabricHealingAbilities`: revival timeout uses live entity reference.
- **New (opt-in):** `/respawndiag`, mixins, `logs/graniteskills-respawn-diag.log`, per-player snapshot files.

**Also in this jar (not required for this test)**

- Large **FallingTree / OreHarvester / vein** multibreak stack (`FabricExternalMultiBreak`, mixins, ledger). Checkpoint: **`passBound` still FAIL** at 256 attribution on disposable probes; **WIP is compiled into this jar** — not excluded.
- **Sidebar / action-bar** lifecycle and HUD changes (missing-player issue **open**).

**Automated checks on disposable (this exact SHA):**

- `join-refresh-probe` + `death-respawn-probe`: **PASS**
- Owner disposable: death/respawn **PASS** (269 and 260) — **not** MAIN-equivalent.

**Config / data migration:** None for jar swap. Existing `config/graniteskills/` and `userdata/*.yml` remain valid. Rollback to 2.3.260 is a straight jar replace (no new schema).

---

## Owner checklist — install (no full server download)

1. **Back up (Granite only)**  
   - `mods/GraniteSkills-2.3.260.jar`  
   - `config/graniteskills/` (folder)  
   - For affected player(s): `config/graniteskills/userdata/<uuid>.yml`  
   - Example MAIN UUID (Deskount): `dddc6aaa-43f5-4203-9eb9-467880fb3cf5.yml`

2. **Stop MAIN** (clean shutdown).

3. **Replace mod**  
   - Remove `GraniteSkills-2.3.260.jar` from `mods/`.  
   - Copy **one** file: `GraniteSkills-2.3.269.jar` → `mods/`.  
   - Confirm no second `GraniteSkills-*.jar` remains.

4. **Do not change**  
   - `granitelib-fabric-0.2.0-alpha.23.jar`  
   - Other mods, world, `server.properties`, **keepInventory=true** gamerule.

5. **Start MAIN** and confirm version in console: `graniteskills 2.3.269`.

6. **Enable diagnostics (no JVM edit required)**  
   - In-game (op level **2** or permission `graniteskills.command.respawndiag`):  
     `/respawndiag on`  
   - Or **server console** (no leading slash):  
     `respawndiag on`  
   - Check: `/respawndiag status` or console `respawndiag status` → **ON**  
   - Timeline file: `<server>/logs/graniteskills-respawn-diag.log`

7. **After testing — disable collection**  
   - `/respawndiag off` or console `respawndiag off`  
   - When runtime is OFF and no JVM `-Dgraniteskills.respawn.diag=true`, tracing stops (new events not recorded).

---

## Controlled MAIN test procedure

**One death first** (expendable gear only). Click **Respawn** once — **do not reconnect** if checking post-respawn behavior.

Without reconnecting, verify:

- Block breaking  
- Item use  
- Combat  
- Health and **standing** inventory avatar (not lying-down corpse pose)

Then a few more deaths on the primary affected player; optionally the second previously affected player.

**keepInventory=true:** Keeping inventory is **expected**. **No grave** — Universal Graves skips graves when keepInventory is true (separate test later).

---

## If failure occurs

1. **Stop** further test deaths.  
2. **Before reconnect**, server console:  
   `respawndiag snapshot <PlayerName>`  
   (e.g. `respawndiag snapshot Deskount`)  
3. Preserve:  
   - `logs/graniteskills-respawn-diag.log`  
   - `logs/graniteskills-respawn-snapshot-<PlayerName>.txt`  
4. Record result against SHA `A1173AC9…` and installed version **2.3.269**.

**Rollback**

1. Stop MAIN.  
2. Remove `GraniteSkills-2.3.269.jar`.  
3. Restore backed-up `GraniteSkills-2.3.260.jar` (SHA `C3A33E26…`).  
4. Start MAIN — expect `graniteskills 2.3.260`. Config/userdata backups need no changes.

---

## Record results here (owner)

| Field | Value |
|-------|-------|
| Date / candidate SHA | |
| Player(s) tested | |
| Outcome (PASS/FAIL) | |
| Notes (pose, actions, second player) | |

Pass on MAIN = observed behavior under **this** full mod stack and profile — not confirmation that 2.269 alone caused or fixed a past incident.

---

## Update after MAIN failure on 2.3.269 (2026-11-22)

**269 failed** on MAIN. Analysis: `docs/solutions/MAIN-death-respawn-269-trace-analysis.md`.

**Next candidate (when owner is ready — do not auto-deploy):**

| Jar | SHA-256 |
|-----|---------|
| `F:\gs-lifecycle-server\profiles\main-controlled-test-269\jars\GraniteSkills-2.3.270.jar` | `BF7EC43C9C87319A729159E3809BDCEF2D499023E993003954A3C28D69D81EEA` |

Change: guard saturation/hunger **trait regen** during death (`isDeadOrDying` / `!isAlive` / `health <= 0`). Disposable `death-respawn-probe` **PASS** on 270.