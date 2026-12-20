# Missing Granite sidebar — owner collection

**Visibility report:** **CLOSED by owner acceptance (2026-11-23)** on Apex MAIN **2.3.274** — previously affected player **now sees** the Granite sidebar (health/mana lines) per owner test. **No confirmed historical root cause** was established (disposable probes never reproduced; production `[SidebarDiag]` collection was not required to close on acceptance).

**Status for engineering:** Treat as **resolved for that player on current MAIN**; retain diagnostic steps below for **future** reports only.

## What we ship (2.3.266+)

- Bounded `[SidebarDiag]` on the server **INFO** log when Granite would refresh the sidebar but binding is blocked (`foreign_display_owner`). Emitted from `FabricSidebarConnectionDiagnostics.logIfSidebarRefreshBlocked` — no extra YAML flag in the shipped Fabric build.
- `FabricSidebarDisplayTracker` records SIDEBAR display-slot ownership per connection (no forced reclaim of a valid foreign sidebar).
- Join-only `recoverStaleForeignIfNeeded` when connection state is stale and no foreign packet was observed.

## Exact commands in the delivered Fabric build

Granite registers **`/toggle`** and **`/abtoggle`** at the server root (permission `graniteskills.command.abtoggle`, default **true** for players). There is **no** `/gs sidebar` command in Fabric.

| Goal | Command |
|------|---------|
| Show current idle action-bar mode (Smart / Always / Off) | `/abtoggle status` or `/toggle status` |
| Cycle Smart → Always → Off | `/abtoggle` or `/toggle` |
| Force Smart | `/abtoggle smart` or `/toggle smart` |
| Force Always (sidebar-related refresh path) | `/abtoggle always` or `/toggle always` |
| Turn off Granite idle bar | `/abtoggle off` or `/toggle off` |

If `action_bar_enabled` is false in operator config, toggle commands respond with the “not enabled” message instead of changing mode.

**Profile sanity (no wipe):** `/profile` (permission `graniteskills.command.profile`) shows loaded skill/mana stats for the executing player.

## Exact collection steps (affected player, production)

1. **Before any workaround:** run **`/abtoggle status`** (or `/toggle status`). Save chat output (`idle_mode=`).
2. Ensure server log level includes **INFO** for `dev.granite.graniteskills` (default Fabric server logging is sufficient for `[SidebarDiag]`).
3. Reproduce once: join → survival → overworld → take damage or spend mana (should trigger Smart refresh).
4. Capture **10–15s** of server `latest.log` around join containing:
   - `[SidebarDiag]` lines (`idle_mode`, `display_owner`, `may_bind`, `reason=foreign_display_owner` when present).
5. From **client** (affected machine): `/abtoggle always` then `/abtoggle smart` — note whether HUD appears.
6. Record other HUD/scoreboard mods (Tab, hybrid sidebar, minigame overlays).
7. Do **not** reset the player profile or delete userdata for this investigation.

## Out of scope for this pass

- Forcing Granite into SIDEBAR when another mod legitimately owns the slot.
- Profile wipes or mass objective cleanup on shared scoreboards.

## Verify (regression only)

`sidebar-foreign-display-probe`, `sidebar-ability-lifecycle-probe`, format, layout, toggle, abtoggle on disposable server — **not** proof the production player case is fixed.