# Litematica / MaLiLib — message path evidence (2026-11-21)

## Installed production pair (owner-reported manual)

| Field | Value |
|-------|--------|
| **Inferred from latest passes** | **GraniteSkills 2.3.255** + **GraniteLib 0.2.0-alpha.23** |
| **Why inferred** | Owner reports **one default grindstone row** and correct disenchant — **FAIL on 2.3.254**, **fixed in 2.3.255**. |
| **Expected Skills SHA-256** | `EC386D1BDB1708D6124B7329E9F96196576A227A2FFF17782F6E5F9EC81A0530` |
| **Owner verify on MAIN** | `Get-FileHash mods\GraniteSkills-*.jar -Algorithm SHA256` (agent did not change production). |

Record **Litematica FAIL** on this **current** pair — not as an unresolved 2.3.254-only regression.

## Mod stack (confirm on client pack)

| Mod | Role |
|-----|------|
| **MaLiLib** | Client library; shared **client-side** message/HUD renderers ([GitHub `maruohon/malilib`](https://github.com/maruohon/malilib), fork/README: client-side masa mods). |
| **Litematica** | Uses MaLiLib for placement/restriction warnings and info overlays ([`litematica.config.Configs`](https://github.com/maruohon/litematica/blob/master/src/main/java/litematica/config/Configs.java)). |

**Action:** Owner should note exact **Litematica** and **MaLiLib** jar versions from the client `mods/` folder when making the coexistence decision.

## Path classification

| Layer | Mechanism | Server observable by Granite? |
|-------|-----------|--------------------------------|
| **Granite idle HP/mana** | Server → `ClientboundSetActionBarTextPacket` (and overlay hook on **server-sent** routes). Content from `action_bar.idle`: `{hp}/{max_hp}❤` … `{mana}/{max_mana} mana` (`messages/global.yml`). | N/A (originated by Granite) |
| **Granite XP / ability bars** | Same server action-bar route when events fire (`ActionBarMessage.XP`, `ABILITY`, etc.). | N/A |
| **Sleeping-mod (PASS)** | Server packet(s) Granite mixins already hook → **verified** on production. | **Yes** — hold/quiet can apply |
| **Litematica / MaLiLib warnings** | **Client-local** render after local placement checks. MaLiLib exposes `enableActionbarMessages` and `actionbarHudTicks` (client config). Litematica can route some warnings to **action bar** or **`MessageOutput.MESSAGE_OVERLAY`** (`easyPlaceWarnings`, `placementRestrictionWarn` — see Litematica issue #76 / library note). | **No** — no server packet for Granite to count |

**Conclusion:** The production Litematica failure is **consistent with client-local action-bar and/or separate MaLiLib message overlay** competing with **Granite server-sent idle action bar**. It is **not** evidence that `external_overlay_hold_ticks` / `external_overlay_quiet_ticks` were misapplied — those only run after **`noteExternalOverlayContent`** (server-observed traffic).

## What the owner sees (symptom record)

| Displaced / hidden | Granite content that wins the same visual band |
|--------------------|-----------------------------------------------|
| Litematica status / placement / easy-place text (exact string depends on client mode & config) | Periodic Granite **idle** line: HP + mana on the **vanilla action bar** (`action_bar.idle` template) when mode is **Smart** or **Always** and idle is enabled |

**Not verified without client capture:** which Litematica output mode (`MESSAGE_OVERLAY` vs action bar) is active on your pack.

## Independent verification done elsewhere

| Evidence | Result |
|----------|--------|
| Disposable **2.3.255** targeted `action-bar-yield`, `action-bar-mode-external` | Server hold/quiet + Smart decay — **PASS** |
| Disposable **grindstone-migration-probe** | Migration + reload + restart — **PASS** |
| Production **packet capture for Litematica** | **Not done** — optional follow-up: client Fabric log + module config dump |