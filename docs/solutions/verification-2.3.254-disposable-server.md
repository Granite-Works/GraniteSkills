# 2.3.254 disposable-server verification (2026-11-21)

**Live pair unchanged:** GraniteSkills **2.3.253** + GraniteLib **0.2.0-alpha.23** — do not deploy 2.3.254 to production without explicit promotion.

## Serialization

Initial full matrix and an overlapping `run-lifecycle.ps1` contended on the same `gs-lifecycle-server` JVM. Retries and lifecycle used `tools/complete_verification_254.ps1` with `.disposable-verify.lock` and `Wait-ServerIdle` between probes.

Evidence:
- `evidence/GraniteSkills-2.3.254/matrix-summary-initial.csv` — first full pass (221 PASS, 42 NO_RESULT, 2 FAIL).
- `evidence/GraniteSkills-2.3.254/matrix-summary-retries.csv` — serialized retry rows (`attempt=retry` / `retry2`).
- `evidence/GraniteSkills-2.3.254/matrix-summary-final.csv` — one row per probe, last verdict (**265 PASS**).
- Per-probe `initial/` and `retry/` subfolders under each probe directory.

## Root causes (initial failures)

| Probe | Initial | Cause | Product? |
|-------|---------|-------|----------|
| **42× NO_RESULT** | NO_RESULT @ ~20–22s, boots=2 | Concurrent java/probe runs; result file never written before timeout/exit | **Environmental** (contention) |
| **backup-runtime** | FAIL | `backups-hold already exists` — prior probe/server exit left hold dir on disk; probe aborts before test | **Environmental** (dirty tree). Retry after baseline + hold cleanup → **PASS** |
| **mysql-restart** | FAIL | `level=1 xp=0 mana=0` — **mysql-suite** had NO_RESULT on initial pass, so restart had no seed row. Retry batch ran restart **before** suite once → still FAIL until **suite then restart** → **PASS** (`level=7 xp=33 mana=17`) | **Environmental** (ordering + contention). Assertions unchanged |

## Mana cooldown (2.3.254)

- Code: `ManaReuseCooldown` cap after `base + perLevel×(level−1)`; bundled `mana_abilities.yml` **v6** restores **200 / −5** (not flat 120/0).
- Production: patch only `base_cooldown` / `cooldown_per_level`; cap is in code — see `mana-cooldown-120-cap.md`.
- Display = enforcement: mana handlers and menus use `ManaAbilitySupplier.getCooldown`; `ManaReuseCooldownTest` covers cap, L18=115, sharp/charged/zero.

## Reconcile sign-off

| Check | Result |
|-------|--------|
| Matrix coverage | 265 probe-src rows, **265 PASS** (`matrix-summary-final.csv`) |
| Runtime hashes | **267** `runtime.txt` files cite GraniteSkills `C73CA97A…` + GraniteLib `8B70AF3D…` |
| AC-LIB-CONSUMER | PASS — `lib-consumer/independent-consumer-result.txt` |
| AC-LIFECYCLE-PACKAGED | PASS — `lifecycle-probe` boot+restart after matrix (retry artifact in `lifecycle-probe/retry/`) |
| AC-MATRIX-FINAL | **NOT STARTED** — product blockers remain |
| Review bundle | `F:\FabricAuraSkills\fabric\GraniteSkills_Review_2.3.254.zip` |