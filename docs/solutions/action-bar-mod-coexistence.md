# Action bar coexistence (server-only product)

## What Granite can observe (server outbound)

| Path | Granite hook | Hold / quiet |
|------|--------------|--------------|
| `ServerPlayer.sendOverlayMessage` | `ServerPlayerOverlayYieldMixin` | Extends `action_bar.external_overlay_hold_ticks` + `external_overlay_quiet_ticks` |
| `ClientboundSetActionBarTextPacket` | `ServerGamePacketListenerActionBarMixin` | Same |
| `ClientboundSystemChatPacket` (`overlay=true`) | Same mixin | Same |

Non-empty → `noteExternalOverlayContent`. Empty → `noteExternalOverlayClear`. Granite idle HP/mana is **not** counted as external.

**Production:** sleeping-mod timing **PASS** — matches this **server-sent** class.

**Cannot observe:** Client mods that draw warnings/HUD **only on the client** (MaLiLib `enableActionbarMessages`, Litematica info overlays) — **no** `noteExternalOverlayContent` → **hold/quiet do nothing** for those messages.

## Hold / quiet — corrected behavior

| Mode | When hold/quiet applies | Client-local mod messages |
|------|------------------------|---------------------------|
| **Smart** | After **server-observed** overlay/action-bar traffic: idle HP/mana deferred; Smart window still decays while suppressed (2.3.255+). | **Not detectable** — idle may resume on schedule and visually cover client-drawn text. |
| **Always** | Same **deferral** when server traffic is observed (`isIdleSuppressedByExternal`). When **not** observed, idle HP/mana is sent **every update period** (no Smart window). | **Not detectable** — usually **worse** readability vs client action-bar text. |
| **Off** | Idle HP/mana **disabled**. Hold/quiet irrelevant to idle. | **XP and ability** action-bar messages **still sent** on server events (`ActionBarMessage.XP`, `ABILITY`, etc.) — **not** full protection from Granite action-bar traffic. |

Tuning `external_overlay_hold_ticks` / `external_overlay_quiet_ticks` is for **server-origin** notifications only (e.g. sleeping-mod). It is **not** a Litematica fix.

## Litematica / MaLiLib evidence

See **`litematica-message-path-2026-11-21.md`**. **2.3.256 candidate:** idle HP/mana moves to **scoreboard sidebar**; action bar reserved for brief Granite events — improves coexistence with client action-bar text but **does not** detect client-local HUD.

**Owner-approved layout (2.3.256):** no client companion required for acceptance of that design. **Retest Litematica with sidebar Always** on disposable/live before closing overlay acceptance.

## Owner choices (approval required — not implemented here)

### 1. Retain current HUD + accepted limitation

- **Behavior:** Default Smart (or current per-player mode); server idle HP/mana + client Litematica/MaLiLib text **share the same screen region** without server arbitration.
- **Tradeoff:** Litematica status may remain unreadable during idle ticks; **no** server change. Client-only workaround: MaLiLib `enableActionbarMessages: false` or Litematica overlay/alignment options (player-side).

### 2. Optional server-only alternative display (future product)

- **Behavior:** e.g. configurable **boss bar** (or other non-action-bar channel) for HP/mana idle; action bar reserved for short XP/ability bursts and **server-observed** deferral rules unchanged.
- **Tradeoff:** Requires implementation + config; boss bar has its own vanilla UI cost; Litematica client overlay may still collide visually if not action-bar routed.
- **Action-bar rule if shipped:** Document explicitly whether idle moves off action bar entirely or only in a named mode.

### 3. Optional client companion (future product)

- **Behavior:** Client mod marks “external HUD busy” or negotiates channel; server suppresses idle sends while flag set.
- **Tradeoff:** Only path to **true** client-aware arbitration; pack mandate for Java users.

**Do not:** require a client mod, ship a HUD redesign, or mark coexistence PASS without owner picking **1**, **2**, or **3** and validating on the live pack.

## Disposable server evidence (2.3.255)

`action-bar-yield-probe`, `action-bar-mode-external-probe` — **server routes only** (`evidence/GraniteSkills-2.3.255/targeted-verification/`).