# Death / respawn malfunction — owner MAIN (2026-11-22)

## Classification

| | |
|---|---|
| Confirmed | Was player-specific death/respawn malfunction; **fixed on MAIN 2.3.270** — **Deskount** (trace + owner PASS) and **second player** (owner PASS, no trace). See `MAIN-death-respawn-270-owner-acceptance.md`. |
| Not observed | Server-wide freeze; other players unaffected |
| Trace-backed hypothesis (2026-11-22) | **`FabricHealthRegenTraits`** heals on death tick **4040** (`deadOrDying` flips false without respawn); see `MAIN-death-respawn-269-trace-analysis.md` |
| Fix candidate | **2.3.270** — skip trait regen when dead/dying/zero HP |
| Retracted | **Stale player after respawn** as confirmed cause (respawn never ran on this trace) |
| Unconfirmed | Other mods blocking `die()` (`die_enter` absent in log) |
| Not evidence | `latest(2).log` from **2.3.255** (no crash); reconnect-only recovery |

**Owner MAIN (owner-managed):** GraniteSkills **2.3.274** on Apex (2026-11-23); death fix originated in **2.3.270** (`MAIN-death-respawn-270-owner-acceptance.md`). Scoped re-confirmation on **2.3.274**: `MAIN-274-owner-acceptance.md`. Agent does not auto-change production. Prior snapshot referenced **2.3.270** (2026-11-22), GraniteLib **0.2.0-alpha.23**, Universal Graves **3.13.0+26.3**, **Polymer bundled 0.18.7+26.3**, Fabric API **0.166.2+26.3** (from `D:\Apex Backup 1.21.11\default\latest.log`). World **`Even More Chickens`** (`server.properties`).

| Artifact | SHA-256 (when known) |
|----------|----------------------|
| `graves-3.13.0+26.3.jar` | `8DF3F188E1511EBF69FFC720059B3508BEDFF1BD2E87F13057989C096B3ED33B` (770 590 bytes) |
| Production Graves config | `D:\Apex Backup 1.21.11\default\config.json` → on-disk `config/universal-graves/config.json` |

**Gamerule:** `keepInventory` is **true** on MAIN (owner-confirmed). Reproduce with this unchanged.

### Inventory on death (corrected baseline)

| Observation | Interpretation on MAIN |
|-------------|-------------------------|
| Player keeps hotbar/armor after death | **Expected** with `keepInventory=true` (vanilla rule), **not** proof that death processing failed |
| No grave at death site | **Expected** — Universal Graves **skips grave creation** when `keepInventory` is true (see bytecode in `GraveUtils.createGrave`) |
| XP on death | Graves config: `storage.experience_type` = `percent_points`, `experience_percent` = **100** — only applies when a grave is created (skipped under keepInventory) |
| Death compass / client death marker | Config has `give_death_compass: true`, but compass is granted on respawn only when `LastGraveId` was set during grave creation — **typically absent** when keepInventory prevents graves |

**Failure signals remain:** Respawn button no-op, death pose in inventory UI, broken interactions until reconnect, secondary-menu respawn workaround — these are independent of inventory retention.

**Owner disposable handoff:** `F:\gs-lifecycle-server\profiles\main-death-repro\OWNER_HANDOFF.md` — join **`127.0.0.1:25568`**, console snapshot `respawndiag snapshot <name>`, jar A/B procedure.

**MAIN trigger (corrected):** failure on **any** death; elytra collision was one example only.

**269 scoped repro (2026-11-22):** **PASS** — `evidence/GraniteSkills-2.3.269/owner-repro-success-2026-11-22/` (mob_attack, `keepInventory=false`). **Disposable comparison** (`keepInventory=true`, **minimal** stack — **not** MAIN-equivalent): **2.3.269 PASS** and **2.3.260 PASS** — `evidence/comparison-keepInventory-true/`. See `death-respawn-comparison-verdict-2026-11-22.md` and `MAIN_PARITY_GAP_ANALYSIS.md`.

**MAIN 2.3.270 (2026-11-22):** Owner **PASS** Deskount (traced) + **second player** (no trace). **Incident closed for production MAIN** at 2.3.270 unless a new failure is reported — see `MAIN-death-respawn-270-owner-acceptance.md`.

**MAIN controlled candidate (prepared, not deployed):** `docs/solutions/MAIN_CONTROLLED_TEST_269_HANDOFF.md` — jar `F:\gs-lifecycle-server\profiles\main-controlled-test-269\jars\GraniteSkills-2.3.269.jar` SHA `A1173AC9…`. **Optional** full-stack repro: `profiles/main-matched-repro/` when owner copies supplied.

**Logging baseline (corrected):** Owner confirms the supplied `latest.log` is **current**. The failure produces **no useful lines in normal logging** — absence of exceptions is **not** evidence of correct death/respawn. Use opt-in Granite diagnostics (`docs/solutions/respawn-diagnostics-enable.md`) and `/respawndiag snapshot` while the player is still broken (before reconnect).

## Mossy test server comparison (available in repo host)

Path: `d:\Moss Bot\MossyBridge\test-server\mods\`

| Mod | Version |
|-----|---------|
| GraniteSkills | **2.3.247** (not 2.3.260) |
| GraniteLib | 0.2.0-alpha.23 |
| mossy-bridge | jar present |
| advancements_plus | 1.6.2 |
| fabric-api | bundled jar |
| **Universal Graves** | **Not installed** |
| **Mossy** gameplay mod | **Not in mods list** (MossyBridge is Discord/worker integration) |

Mossy server does **not** mirror MAIN’s Graves stack; compare only for Granite lifecycle patterns (join refresh probe PASS on 2.3.247+).

## Diagnostics build **2.3.269** (disposable / owner throwaway — not MAIN)

Bounded respawn tracing + `/respawndiag` — see `docs/solutions/respawn-diagnostics-enable.md`. Disposable probes (join-refresh, death-respawn) **PASS** with Graves/Polymer present and `-Dgraniteskills.respawn.diag=true` in `user_jvm_args.txt`.

## Candidate fix **2.3.268** (disposable only — not promoted to MAIN)

| Change | Purpose |
|--------|---------|
| `FabricPlayerLifecycle.handlePlayerReplaced` | Sidebar tracker drop, multibreak clear, `refreshOnlineUser` on entity replacement |
| `FabricPlayerEntityRefs.livePlayer` | Prefer `PlayerList`, fall back to bound `FabricUser` entity when alive |
| `FabricHpTrait.reload` | Apply max-HP on server thread when already synchronous; deferred tasks resolve **live** entity by UUID |
| `FabricHealingAbilities` revival timeout | Same live-entity resolution |
| `FabricRespawnDiagnostics` | Opt-in `-Dgraniteskills.respawn.diag=true` |

**Disposable probes (gs-lifecycle-server, 2026-11-22):**

| Probe | Result |
|-------|--------|
| `join-refresh-probe` | **PASS** (24.0 max HP all stages) |
| `death-respawn-probe` | **PASS** (corpse dead, rebind + 24.0 on live entity) |

**Regression found during probe work:** deferring all `FabricHpTrait.reload` work via `server.execute()` made trait application one tick late — probes (and real respawn in the same tick) saw base 20 HP until a later tick. Fixed by applying immediately when `server.isSameThread()`.

**Not demonstrated:** client Respawn button / elytra collision path; Universal Graves inventory; MAIN production logs.

**JAR SHA-256:** `EAF82CEA323878AE392181CEC6A1F15F7FE9EDA076A7D0B48F427101B852F837` (`GraniteSkills-2.3.268.jar`)

## Granite 2.3.260 relevant hooks (code review)

- `FabricPlayerLifecycle`: `AFTER_RESPAWN` → `rebindRespawned` → `refreshOnlineUser` (rebind `FabricUser`, traits, stats).
- `FabricHealingAbilities`: second `AFTER_RESPAWN` → `revival` (also rebinds); `LEAVE` → `clearRevival`.
- `FabricHpTrait.reload`: schedules `setHealth(captured ServerPlayer, …)` — **stale entity risk** if task runs after entity replacement.
- `FabricSidebarLifecycle`: `JOIN` drops sidebar tracker; **no respawn hook** to reset display binding.
- Disposable `join-refresh-probe`: synthetic entity swap + rebind only; **does not** test kill/respawn button or interaction locks.

## Evidence still required from owner (no MAIN changes by agent)

Copy into a scratch folder (do not delete world/playerdata):

1. `mods/` listing with SHA-256 per jar (Graves, Polymer, GraniteSkills, GraniteLib, Fabric API, other death/inventory mods).
2. `config/universal-graves/` (or equivalent) full tree.
3. `plugins/GraniteSkills/` or `config/graniteskills/` — `config.yml`, `skills.yml` (death reset, abilities, HP trait).
4. `server.properties` — `force-gamemode`, spawn settings; per-world `gamerule keepInventory` for dimension where death occurred.
5. Bounded log excerpt: **±30s** around one failed respawn (`debug.log` / `latest.log`) including `graniteskills`, `grave`, `polymer`, `respawn`, `Exception`.
6. Client log same window (if elytra/client pose relevant).
7. Confirm whether **MossyBridge** mod runs on MAIN (unlikely from name; verify `mods/`).

## Disposable isolation matrix (to run)

| # | Granite | Universal Graves | Notes |
|---|---------|------------------|-------|
| A | 2.3.260 or fix candidate | Yes + Polymer | Match MAIN |
| B | Yes | No | |
| C | No | Yes | |
| D | No | No | Vanilla baseline |

Reproduction sequence: combat → low HP → elytra + firework → wall impact → **first** Respawn click only (capture) → full owner sequence if needed.

## Owner checklist (after fix candidate)

- [ ] Normal Respawn works without secondary menu.
- [ ] Health, pose, block/entity interaction, combat, inventory on respawn (no reconnect).
- [ ] Grave create/retrieve matches **actual** `keepInventory` + Graves config (not assumed).
- [ ] Other players unaffected; sidebar/ability state correct after respawn.