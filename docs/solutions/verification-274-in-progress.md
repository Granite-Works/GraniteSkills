# Disposable verification — GraniteSkills 2.3.274 (**complete**)

**Jar bytes:** `BA4CC1E67D3337D8BE1C4ED70A8DEC30CC39F52CF71585C82303697360A465C1`  
**Apex MAIN:** Owner at **2.3.274** — agent does not change production.

## Matrix

| Metric | Value |
|--------|--------|
| **matrix-summary-final.csv** | **278/278 PASS** |
| MySQL | Portable **MySQL 8.4.13** `F:\gs-lifecycle-server\deps\mysql-8.4.13-winx64` + `mysql84-data` on **127.0.0.1:3307** (not Docker; not MariaDB) |

### MySQL campaign (2026-11-23)

Order executed: `mysql-suite` → `mysql-migration` → **`mysql-suite` (re-seed)** → `mysql-restart`.

`mysql-migration-probe` drops and recreates legacy/granite tables for rename tests; offline restart fixture must be re-seeded before `mysql-restart` (documented in probe design, not a jar defect).

Verified on evidence `runtime.txt` for suite/migration/restart: **GraniteSkills-2.3.274.jar** sha256 `BA4CC1E67…65C1`, **mysqlVersion=8.4.13**.

## Acceptance (after `upd_acceptance_matrix.py 2.3.274`)

- **AC-HUD-MYSQL**, **AC-MYSQL-***, **AC-MIGRATION-SQL**: **PASS** with 274 runtime refs
- **AC-MATRIX-FINAL**: **NOT STARTED** — disposable matrix complete; waits on **AC-CLIENT-JAVA** only
- **AC-CLIENT-JAVA**: **NOT STARTED** — see `docs/solutions/AC-CLIENT-JAVA-274-remaining.md`
- **AC-CLIENT-EXTERNAL-OVERLAY** / **AC-PACK-PRODUCTION**: scoped owner **PASS** (unchanged)
- Bedrock/Geyser: **EXCLUDED**

## Review bundle

Rebuilt after final matrix + acceptance: `fabric/GraniteSkills_Review_2.3.274.zip` (see latest `make_review_bundle.py` console sha256).