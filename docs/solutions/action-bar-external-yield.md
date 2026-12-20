# External action bar yield (server)

## Routes (Minecraft 26.3)

Granite observes outbound traffic via:

- `ServerPlayer.sendOverlayMessage` → overlay `ClientboundSystemChatPacket`
- `ClientboundSetActionBarTextPacket` (mixin on `ServerCommonPacketListenerImpl.send`)
- overlay flag on `ClientboundSystemChatPacket`

Granite idle HP/mana uses `FabricUiProvider.sendActionBar` → `sendOverlayMessage` under `FabricActionBarOverlayContext` (not counted as external).

## Client overlay lifetime (Java 26.3, verified)

From `net.minecraft.client.gui.Hud` in the merged MC 26.3 sources jar:

- `setOverlayMessage(Component, boolean)` sets `overlayMessageTime = 60`
- Each client tick decrements `overlayMessageTime`
- While `overlayMessageTime > 0`, the message renders; opacity uses the last **20** ticks (`alpha ∝ overlayMessageTime / 20`)

Server-side Granite matches that hold using **server tick** deadlines on Fabric (`FabricActionBarManager.currentServerTick()`), configurable via `action_bar.external_overlay_hold_ticks` (default 60). Optional `action_bar.external_overlay_quiet_ticks` adds extra ticks before idle resumes when mods never declare duration on the wire.

`EXTERNAL_OVERLAY_GAP_NANOS` remains for headless tests without a live server tick.

**Open client defect (2026-11-21):** disposable-server HUD probes PASS, but live Java playtest reports external notifications replaced by HP/mana too quickly to read (`AC-CLIENT-EXTERNAL-OVERLAY`). Treat server packet-count probes and client readability as separate acceptance gates.

**Geyser / Bedrock:** overlay packet mapping and client fade are **not** verified here; the Java 60-tick model is the authoritative fallback.

## Smart / Always / Off

- **Always:** idle timer runs whenever enabled; suppressed while `isExternalOverlayActive`.
- **Smart:** `refreshSmartWindow` (tick decay) runs **during** external occupancy; idle lines still suppressed until occupancy ends.
- **Off:** occupancy tracked for deferred prompts; no idle HP/mana packets.

## What server probes establish (2.3.250)

| Probe | Establishes |
|-------|-------------|
| `action-bar-lifetime-probe` | Injected external `sendOverlayMessage` + **scoreboard** Granite idle (`route=scoreboard_sidebar_plus_injected_overlay` on 2.3.274). Positive sidebar baseline; no overlay idle lines during external (`idleOverlayPeakDuringExternal==0`); sidebar peak **≥** hold-start; post-release sidebar **>** hold-start; Smart ticks decay during external (`smartTicksMid > smartTicksAfter`). Timestamped `packetTrace`. |
| `action-bar-hud-probe` | Same injected overlay route; phases Always (post-release idle), Smart **active** (resumes while window left), Smart **expired** (no idle after release), **Off** (flat). Multi-tick hold sampling; `packetTrace` with `t<tick>:idle\|ext:`. |
| `action-bar-yield-probe` | **Direct** `FabricActionBarYieldPackets` + `connection.send` relay (`routeClear=direct_…`). Explicit `ClientboundSetActionBarTextPacket` clear drops occupancy immediately; idle resumes after clear. |
| `action-bar-mode-external-probe` | Off/Always/Smart + `requestIdlePrompt` during external; deferred prompt survives until hold ends. |
| `abtoggle-probe` | Three-mode cycle unchanged. |

**Not established by probes:** client fade shape, Geyser visual timing, mods that resend faster than 60 ticks.