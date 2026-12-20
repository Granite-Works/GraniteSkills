# Apex MAIN — GraniteSkills 2.3.274 scoped owner acceptance (2026-11-23)

**Owner installed and tested on Apex MAIN.** These are **scoped behavioral passes** from owner checklist + playtest — not a substitute for full disposable matrix or whole-product ledger completion.

**Jar on MAIN:** GraniteSkills **2.3.274**  
SHA-256: `BA4CC1E67D3337D8BE1C4ED70A8DEC30CC39F52CF71585C82303697360A465C1`

GraniteLib on MAIN: **0.2.0-alpha.23** (unchanged stack assumption; verify on server if needed).

## Scoped owner passes (confirmed 2026-11-23)

| Area | Owner result | Automated corroboration (disposable, same jar bytes) |
|------|----------------|--------------------------------------------------------|
| Natural tree felling (FallingTree) | Multi-log XP with **combined notification** | `falling-tree-xp-probe` **PASS** (core + 499/500/501 owner fixtures) |
| Ore Harvester | XP and notifications correct | `ore-harvester-*` + `vein-xp-notification-probe` **PASS** |
| Death / respawn / interactions | Work as expected | `death-respawn-probe`, `trait-regen-death-probe`, `join-refresh-probe` **PASS** |
| Sidebar ability lifecycle | Works; Smart / Off behavior OK | `sidebar-ability-lifecycle-probe`, `toggle-probe`, `abtoggle-probe` **PASS** |
| Missing Granite sidebar (prior report) | **Player now sees sidebar** — owner acceptance | Disposable probes never reproduced; **no confirmed historical root cause** (see `sidebar-missing-player-collection.md` § closure) |

| Litematica / action-bar coexistence | **PASS** (scoped) — owner confirmed usable on Apex MAIN 274 |
| Production mod pack smoke | **PASS** (scoped) — checklist on live pack with 274 |

## What this acceptance does **not** claim

- Exhaustive **AC-CLIENT-JAVA** menu/ability matrix (not re-run for 274).
- Server proof of **client-only** MaLiLib/Litematica drawing (by design unobservable on server).
- Formal **GUI-scale** sweep or **Bedrock/Geyser** stack (deferred).
- Disposable **265-probe matrix** until `complete_verification_274.ps1` finishes (see evidence).

## Out of scope for ledger whole-product closure

- **Whole-product** `fabric/FULL_COMPLETION_LEDGER.md` may remain **INCOMPLETE** while formal cases finish automation.
- Disposable-only harness gaps (`handoff-verify` filename, `sidebar-mode-persist` two-boot) — see `CANDIDATE_274_VERIFICATION.md`.

## Evidence

- Candidate / disposable: `F:\gs-lifecycle-server\evidence\GraniteSkills-2.3.274\candidate-verification\`
- Review ZIP: `F:\FabricAuraSkills\fabric\GraniteSkills_Review_2.3.274.zip` (`DC0160C26…8CE5A`, 2026-11-23)
- Engineering: `fallingtree-274-execution-stack-handoff.md`, `fallingtree-boundary-xp-tolerance-1.0.md`

## Supersedes (MAIN version line only)

Death/respawn **incident closure** remains valid from **2.3.270** validation; **274** retains that fix and adds FallingTree multibreak handoff. Update production runbook references from 270 → **274** for jar identity only.