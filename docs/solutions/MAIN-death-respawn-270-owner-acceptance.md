# MAIN 2.3.270 — owner death/respawn acceptance (2026-11-22)

**Jar on MAIN:** GraniteSkills **2.3.270** (SHA-256 `BF7EC43C9C87319A729159E3809BDCEF2D499023E993003954A3C28D69D81EEA`). **Do not auto-upgrade MAIN.**

## Results

| Player | Source | Outcome | Diagnostic trace |
|--------|--------|---------|------------------|
| **Deskount** (`dddc6aaa-43f5-4203-9eb9-467880fb3cf5`) | Owner test + `respawndiag` capture | **PASS** — respawn completes; health sane after respawn | Yes — `F:\gs-lifecycle-server\evidence\MAIN-success-270-analysis\`, `graniteskills-respawn-diag.log` |
| **Second player** | Owner acceptance (2026-11-22) | **PASS** — death/respawn behavior confirmed correct | **Not claimed** — no trace archive |

## Notes

- Second acceptance is **behavioral only** (owner-reported); not a duplicate of Deskount’s trace-backed validation.
- Fix in 2.3.270: `FabricHealthRegenTraits` skips regen while dead/dying/zero HP (see `death-respawn-trait-regen-interrupt.md`).
- Entity id fields (`copy_from` 182→890 vs snapshot `livePlayerRef=182`): see `MAIN-respawn-entity-id-fields.md` — consistent with PASS.

## Evidence pointers

- Deskount trace: `F:\gs-lifecycle-server\evidence\MAIN-success-270-analysis\OWNER_RESULT.md` (updated)
- Incident / inventory baseline: `death-respawn-incident-MAIN.md`
- Vanilla vs Granite XP: `vanilla-xp-death-granite-audit.md`