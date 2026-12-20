# Ledger reconcile — owner MAIN 2.3.274 (2026-11-23, updated)

## Recorded

- **Owner scoped passes** → `MAIN-274-owner-acceptance.md`
- **Missing-sidebar visibility** → **CLOSED** by owner acceptance (`sidebar-missing-player-collection.md`); **no confirmed historical cause**
- **Jar SHA-256:** `BA4CC1E67D3337D8BE1C4ED70A8DEC30CC39F52CF71585C82303697360A465C1` (unchanged)
- **Review ZIP:** `GraniteSkills_Review_2.3.274.zip` SHA-256 `6D3FEBC00E8998000BA705C8995F9E1C7DD67FF225C9128174F21415AB7EEA55`
- **Disposable matrix:** **278/278 PASS** on 274 bytes; MySQL via portable **8.4.13** on `127.0.0.1:3307` (`verification-274-in-progress.md`)

## Whole-product completion

**Still INCOMPLETE** per `fabric/FULL_COMPLETION_LEDGER.md`. Owner MAIN promotion ≠ ledger closure.

## Acceptance reconciled

| ID | Status | Note |
|----|--------|------|
| **AC-CLIENT-EXTERNAL-OVERLAY** | **PASS** (owner-scoped) | Litematica/action-bar coexistence on MAIN; remainder: MaLiLib client draw, GUI-scale matrix |
| **AC-PACK-PRODUCTION** | **PASS** (owner-scoped) | Owner production-pack checklist; remainder: full mod pairwise / disposable clone |
| **AC-CLIENT-BEDROCK** / **AC-LIFECYCLE-GEYSER** | **EXCLUDED** | Unchanged |
| **AC-LIB-CONSUMER** | **PASS** | `IndependentMenuConsumerTest` + evidence `lib-consumer/` (alpha.23 jar) |
| **AC-MATRIX-FINAL** | **NOT STARTED** | Disposable matrix 278/278 PASS; blocked on **AC-CLIENT-JAVA** only |
| **AC-HUD-MYSQL** + **AC-MYSQL-*** + **AC-MIGRATION-SQL** | **PASS** | `mysql-suite` / `mysql-migration` / `mysql-restart` + `runtime.txt` sha256 match |
| **AC-CLIENT-JAVA** | **NOT STARTED** | Checklist `AC-CLIENT-JAVA-274-remaining.md` (274 jar not covered by historical 2.3.250–255 notes) |

## Verified on 274 bytes (disposable highlights)

- **FallingTree** owner fixtures (499/500/501), **handoff-verify-probe**, **sidebar-mode-persist** (two-boot), full applicable probe matrix except MySQL
- Initial FAIL/COMPILE_FAIL artifacts preserved under probe `initial/` / `retry/` (harness drift, not relabeled)

## Remaining required work

1. **AC-CLIENT-JAVA** — owner completes checklist `docs/solutions/AC-CLIENT-JAVA-274-remaining.md` on MAIN **2.3.274** (`BA4CC1E67…65C1`).