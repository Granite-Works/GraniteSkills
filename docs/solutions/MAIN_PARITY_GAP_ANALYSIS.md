# MAIN vs disposable — parity gap analysis (2026-11-22)

**Label:** The current `gs-lifecycle-server` setup is a **minimal Graves+Polymer+Granite probe**, **not** MAIN-equivalent. Disposable 260/269 comparison **does not** confirm a MAIN fix.

## Evidence sources

| Source | Use |
|--------|-----|
| `D:\Apex Backup 1.21.11\default\latest.log` | MAIN runtime mod list (GS **2.3.260**, ~160 mods) |
| `D:\Apex Backup 1.21.11\default\server.properties` | Host settings (port 15287, online-mode, world name) |
| `D:\Apex Backup 1.21.11\default\config.json` | Universal Graves production config |
| `F:\gs-lifecycle-server\` | Minimal disposable (8 mods, flat world) |
| Comparison archives | `evidence/comparison-keepInventory-true/` |

**Stale:** Apex `mods/` folder on disk lists **GraniteSkills-2.3.179.jar** — contradicts `latest.log` (**2.3.260**). Use owner-supplied **current** `mods/` SHA listing for parity staging, not backup folder alone.

---

## Mod stack

| | MAIN (log) | Minimal disposable |
|---|-----------|-------------------|
| Mod count | ~**160** | **8** |
| GraniteSkills | **2.3.260** | 260 or 269 (tested) |
| GraniteLib | **0.2.0-alpha.23** | 0.2.0-alpha.23 |
| Universal Graves | 3.13.0+26.3 | Same jar |
| Polymer bundled | 0.18.7+26.3 | Same |
| Fabric API | 0.166.2+26.3 | Same |
| FallingTree | Yes (on MAIN) | Yes (probe server) |
| **Absent on disposable** | LuckPerms, Geyser, Floodgate, Trinkets, Lithium, FerriteCore, Inventory Management, InvView, ServerBackpacks, ElytraTrims, Armored Elytra, Player Locator+, TerraBlender, Dungeons Arise, JamLib, Kotlin, Spark, Malilib, Wide Mining, many QoL mods | — |

**Risk mods for death/respawn (untested on disposable):** Trinkets, ElytraTrims, Armored Elytra, Inventory Management, Geyser/Floodgate (if Bedrock path), Lithium (entity/movement), PolyDecorations.

---

## Configuration

| Item | MAIN | Disposable |
|------|------|------------|
| Graves | `config/universal-graves/config.json` (Apex copy used) | Same file copied |
| Granite `config.yml` / skills | Production tree under MAIN (partial in Apex `graniteskills/`) | Probe/`_config-baseline` + lifecycle userdata |
| LuckPerms | **Yes** | H2 folder present but **not** parity with MAIN groups |
| keepInventory | **true** (owner) | true (comparison runs) |
| SQL/storage | MAIN may use MySQL (GS bundles connector) | YAML local on disposable |

---

## World / datapacks

| | MAIN | Disposable |
|---|------|------------|
| Level | **Even More Chickens** (`minecraft:normal`, structures) | **lifecycle-world** (**flat**) |
| Host | Remote `172.240.4.12:15287`, **online-mode=true** | `127.0.0.1:25568`, **online-mode=false** |
| allow-flight | **false** (MAIN properties) | **true** (elytra testing) |
| view-distance / simulation | 10 / 10 | 2 / 2 |
| spawn-protection | 16 | 0 |
| Datapacks / TerraBlender / Dungeons Arise | MAIN has | **None** on minimal |

---

## Player progression / profile

| | MAIN | Disposable |
|---|------|------------|
| Test player | Owner production UUID/profile, skills, HP traits, abilities, modifiers | **Deskount** offline UUID, probe/grind **not** MAIN export |
| Granite userdata | Apex backup has multiple `userdata/*.yml` (not matched to Deskount) | `config/graniteskills/userdata/` from probe runs |

**MAIN owner test identity (from Apex log):** `Deskount` → UUID **`dddc6aaa-43f5-4203-9eb9-467880fb3cf5`**; backup includes `graniteskills/userdata/dddc6aaa-43f5-4203-9eb9-467880fb3cf5.yml` (verify current before use).

**Required for MAIN-matched repro:** copy owner-approved **`userdata/<uuid>.yml`** + optional playerdata from MAIN **copy** (never live edit MAIN). Disposable tests used **offline** `7861cb68-...` — **not** the MAIN profile.

---

## Connection / client

| | MAIN | Disposable |
|---|------|------------|
| Auth | Online (Microsoft) / possible Floodgate | Offline |
| Client mod set | Full MAIN client mods | Single-player test client unknown parity |
| Latency / proxy | Hosted | Loopback |

---

## MAIN-matched reproduction (prepared, not run)

**Path:** `F:\gs-lifecycle-server\profiles\main-matched-repro\`

**Staging checklist (copies only):**

1. Full **`mods/`** from owner current MAIN (or latest verified manifest) → profile `mods-staging/`
2. `config/universal-graves/` from Apex/MAIN copy
3. `config/graniteskills/` **production** `config.yml`, `skills.yml`, menus — from MAIN copy
4. `config/luckperms/` from MAIN copy (or export)
5. **World slice** or full `Even More Chickens` region — owner provides **sanitized world copy** (not MAIN live)
6. `server.properties` template in profile with MAIN ports replaced for local bind (e.g. **25569** to avoid clash)
7. GraniteSkills jar: **2.3.260** baseline vs **2.3.269** candidate — single-variable tests only after stack matches

**Script:** `profiles/main-matched-repro/STAGE_FROM_OWNER_COPIES.ps1` (placeholders until owner paths supplied)

**Diagnostics:** 2.3.269+ only (`-Dgraniteskills.respawn.diag=true`). Baseline 260: owner checklist + `latest.log` slices.

---

## Remaining differences (explicit)

Until the staging checklist is complete, these **remain unknown or unclosed**:

1. ~**150** mods not loaded on disposable  
2. Production **world terrain/structures** vs flat  
3. **Online-mode** + real UUID vs offline Deskount  
4. **MAIN player Granite profile** (skills, HP, Revival, sidebar) vs disposable grind  
5. **LuckPerms** / permission multipliers on abilities  
6. **allow-flight** false on MAIN (elytra incident path)  
7. **Geyser/Floodgate** if affected player uses Bedrock  
8. Whether failure requires **load** / **entity count** / **specific dimension**

---

## Owner actions (when ready — not routine mob retest)

Provide **copies** (scratch folder, not MAIN):

- Current `mods/` with SHA-256 per jar  
- `config/graniteskills/` + `config/universal-graves/` + `config/luckperms/`  
- `userdata/<uuid>.yml` for affected player(s)  
- Optional: sanitized `Even More Chickens` overworld region or full world zip  
- Confirm `gamerule keepInventory` in death dimension  

**Do not** repeat minimal-server 260 vs 269 mob tests until a gap above is closed.

---

## FallingTree / sidebar checkpoint

Unchanged: `docs/solutions/CHECKPOINT_FALLINGTREE_SIDEBAR_2026-11-22.md`. Resume after MAIN-matched repro attempt or explicit owner direction.