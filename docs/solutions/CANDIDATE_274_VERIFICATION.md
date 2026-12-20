# GraniteSkills 2.3.274 — disposable verification + owner MAIN

**Apex MAIN (owner, 2026-11-23):** **2.3.274** installed and scoped acceptance recorded — `MAIN-274-owner-acceptance.md`. Agent/repo does **not** auto-deploy production.

## Packaged artifact

| File | SHA-256 |
|------|---------|
| `fabric/build/libs/GraniteSkills-2.3.274.jar` | `BA4CC1E67D3337D8BE1C4ED70A8DEC30CC39F52CF71585C82303697360A465C1` |
| `GraniteSkills-2.3.274-sources.jar` | (see review ZIP `jars/ARTIFACTS.txt`) |
| `granitelib-fabric-0.2.0-alpha.23.jar` | bundled in review ZIP |

Evidence: `F:\gs-lifecycle-server\evidence\GraniteSkills-2.3.274\candidate-verification\`

Review ZIP: `F:\FabricAuraSkills\fabric\GraniteSkills_Review_2.3.274.zip`  
SHA-256: `DC0160C26AEAB4CC0D69FFCE422C249405369830A48C3E2EBB8DB2665DD8CE5A` (2026-11-23 refresh; includes doc + handoff probe filename fix)  
Staging dir: `F:\FabricAuraSkills\fabric\review-bundle-2.3.274\` (jars, probes, evidence, scripts, buildable source)

## Disposable probe matrix (exact jar above)

| Probe | Verdict | Notes |
|-------|---------|--------|
| `falling-tree-xp-probe` | **PASS** | Core + placed/overlap/foliage/intruder + 499/500/501 compact fixtures |
| `xp-multiblock-probe` | **PASS** | Multibreak / cleanup paths |
| `vein-xp-notification-probe` | **PASS** | Aggregated vein XP |
| `ore-harvester-vein/activation/nearby/cancel` | **PASS** | OH + placed rejection |
| `trait-regen-death-probe` | **PASS** | Death regen guard (270-class fix) |
| `death-respawn-probe` | **PASS** | Rebind + HP |
| `join-refresh-probe` | **PASS** | Join refresh / traits |
| `sidebar-foreign-display` | **PASS** | Foreign ownership |
| `sidebar-ability-lifecycle` | **PASS** | Readied/active/cooldown rows |
| `sidebar-format` / `sidebar-layout` | **PASS** | Format + objectives |
| `toggle-probe` / `abtoggle-probe` | **PASS** | Sidebar mode toggles |
| `lifecycle-quit-probe` | **PASS** | Quit / messaging |
| `sidebar-mode-persist-probe` | **PASS** | **Two-boot** run (seed then reload); matrix single-boot PASS path flaky — see below |
| `handoff-verify-probe` | **PASS** | Writes `handoff-verify-probe-result.txt` (+ legacy `handoff-verify-result.txt`); JVM via `user_jvm_args.txt` |

## FallingTree boundary reconciliation (274)

Independent checks on disposable run:

- **Attribution (integer):** 499 / 500 unique positions on below/at.
- **Vein vs progress:** `|TIGHT_EPS=0.05|` on full-boundary chops.
- **Ledger + origin vs progress:** `|progressDelta − (ledger + originExpected)| ≤ 1.0` on below fixture only (see `fallingtree-boundary-xp-tolerance-1.0.md`).
- **501 ABORT:** one attributed break, ~500 logs remain, origin-only XP.

Column `expectedBelow` BFS simulation remains **diagnostic** in probe output (may differ from progress when level-bar stepping differs); **PASS does not require** `|progress − expectedBelow| ≤ 0.05` for below.

## Probe harness caveats (not Granite regressions)

1. **`sidebar-mode-persist-probe`** requires **two** server boots; matrix single-boot may FAIL unless two-boot script used (owner persist validated manually + disposable toggle probes PASS).
3. **`run-probe.ps1`** now forwards `user_jvm_args.txt` lines for respawn diag checks.

## Sidebar missing-player visibility

**Closed (2026-11-23)** — owner acceptance on MAIN 274; see `sidebar-missing-player-collection.md`. **No confirmed historical root cause.**

## Owner checklist (historical pre-MAIN promotion)

- [x] Owner installed **2.3.274** on Apex MAIN (2026-11-23).
- [ ] Verify SHA-256 on production jar matches table above after copy.
- [ ] Owner FallingTree: `maxScanSize=500`, `maxSize=500`, `minSize=0`, `ABORT`.
- [ ] Playtest one 499-class dark oak chop: vein total ≈ progress; no missing-row XP.
- [ ] Re-run death/respawn on staging if parity matters (probes passed on disposable).
- [ ] For missing-sidebar player: run collection steps § above; do **not** wipe profile.
- [ ] Promote to MAIN only after staging sign-off (jar + config + Graves stack unchanged).