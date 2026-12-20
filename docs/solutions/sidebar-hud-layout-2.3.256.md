# Sidebar HUD layout (owner-approved) — 2.3.256 candidate

**Production stays unchanged** until owner installs. Bedrock/Geyser/Floodgate deferred.

## Placement

| Content | Channel |
|---------|---------|
| Health / mana | **Scoreboard sidebar** (middle-right), compact 3-line objective per player (`gs<uuid>`) |
| Skill XP / maxed | **Boss bar only** (config `boss_bar.enabled`; `action_bar.xp` / `maxed` stay off) |
| Abilities, combat pause text, Charged Shot, brief combat | **Action bar** (`ActionBarMessage.ABILITY`, event sends) |
| Level-up chat/titles, commands | Unchanged |

## `/toggle` and `/abtoggle`

Cycle **Smart → Always → Off → Smart**. Explicit `smart`, `always`, `off`, `status` unchanged. Mode persists in userdata (YAML/MySQL).

| Mode | Sidebar |
|------|---------|
| **Always** | Continuous HP/mana sidebar updates |
| **Smart** | Existing triggers (join, world change, HP/mana tuple, combat window, mana regen via tuple) + timer decay; hides when window expires |
| **Off** | Sidebar cleared; brief action-bar events still allowed |

## Conflict note

Granite uses **dedicated objectives** `gsXXXXXXXXXXXX` (12 hex) per player, not vanilla player-list or team objectives. If another plugin forces a global sidebar objective, clients may still show only one sidebar — owner should verify on the live pack (e.g. Litematica **Always** retest).

## Disposable evidence

- `SmartWindowExpireTest` (common) — Smart/Always/Off sidebar behavior
- Disposable **2.3.256** (`tools/run_targeted_verification_256.ps1`): toggle/abtoggle, yield (graniteIdleAb=0), hud/external sidebar coexistence, `sidebar-layout-probe` (dual `gs*` objectives, boss-only XP, boss-off no AB fallback), YAML persist, vein XP, grindstone migration — **PASS** 2026-11-21. Evidence: `F:\gs-lifecycle-server\evidence\GraniteSkills-2.3.256\targeted-verification\`.
- **Objective names** use first 12 hex digits of UUID (`gs` + 12hex); two players whose UUIDs share that prefix share one server objective record (per-player packets still scoped). Extremely rare; unrelated `foreign_sidebar_probe` objective preserved.

## Candidate jar

`fabric/build/libs/GraniteSkills-2.3.256.jar` — see ledger for SHA-256 after build.