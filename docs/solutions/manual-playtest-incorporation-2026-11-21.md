# Manual playtest & deployment record (2026-11-21)

## Production server — **confirm jar on MAIN**

| Field | Value |
|-------|--------|
| **Owner-reported latest manual** | **GraniteSkills 2.3.255** + **GraniteLib 0.2.0-alpha.23** |
| **Expected Skills SHA-256** | `EC386D1BDB1708D6124B7329E9F96196576A227A2FFF17782F6E5F9EC81A0530` |
| **Inference** | Grindstone **PASS** on MAIN implies **2.3.255** (duplicate row was **FAIL on 2.3.254**). |
| **Agent policy** | Did **not** modify production jars. Owner verifies hash on server. |

**Historical pair (superseded for live manual):** 2.3.254 `C73CA97A…` — matrix **265/265** disposable remains historical only (`matrix-summary-final.csv`).

## Latest owner manual — PASS (scoped)

| Item | Verdict |
|------|---------|
| Forging — one default grindstone row | **PASS** |
| Disenchant / grindstone XP | **PASS** |
| Both toggle commands | **PASS** |
| Sleeping-mod notification timing | **PASS** |
| *(Prior 2.3.254/255 scope still valid unless retested)* Sorcerer localization, Lucky Table/Bleed, vein notify, mana reuse cooldown | **PASS** (prior record) |

## Latest owner manual — FAIL

| Item | Verdict | Notes |
|------|---------|--------|
| Litematica vs Granite action bar | **FAIL** | Current install — see `litematica-message-path-2026-11-21.md` + coexistence choices |

## Grindstone blocker — **CLOSED**

| Layer | Evidence |
|-------|----------|
| Disposable upgrade | `F:\gs-lifecycle-server\evidence\GraniteSkills-2.3.255\grindstone-migration-probe\` — custom source kept, reload + restart, 36 XP once |
| Owner manual | One default row + disenchant **PASS** on MAIN (2.3.255 inferred) |

## Disposable verification (2.3.255 jar `EC386D1B…`)

| Suite | Location |
|-------|----------|
| 6 targeted probes + grindstone migration | `evidence/GraniteSkills-2.3.255/targeted-verification/targeted-summary.csv` |

## If production is still on 2.3.254

Only applies if hash check shows **2.3.254**: grindstone row remains **FAIL**; use candidate **`GraniteSkills-2.3.255.jar`** at `fabric/build/libs/` after backup + `graniteskills reload`. Otherwise **skip** — owner is past this step.

## Acceptance

**INCOMPLETE** — `AC-CLIENT-EXTERNAL-OVERLAY` (Litematica owner choice + validation), `AC-PACK-PRODUCTION`, `AC-MATRIX-FINAL` NOT STARTED. Bedrock/Geyser/Floodgate **deferred**.