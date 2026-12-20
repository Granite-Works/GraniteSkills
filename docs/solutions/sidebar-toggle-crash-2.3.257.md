# Sidebar toggle crash + unformatted text (2.3.257)

## Reported (2.3.256 production install)
- Rapid **Smart → Always → Off** via `/toggle` and `/abtoggle` could **crash** the server.
- Sidebar showed **literal/unstyled** text (missing MiniMessage colors/symbols).

## Root causes (disposable repro, not owner crash log)
1. **Toggle hide** called `Scoreboard#removeObjective` while the idle task could still **show** the sidebar on the same tick → server scoreboard race.
2. **Objective id** used only 12 UUID hex digits → **collisions** and shared server objectives between players.
3. **Message path**: production `messages_en.yml` often lacks `sidebar.*` (only in bundled `global.yml`) → `getMsg` returned unresolved paths; tags appeared raw.

## Fixes (2.3.257)
- `FabricGraniteSidebarScoreboard`: per-player lock; **hide** clears client display + resets scores but **does not** remove the server objective; **disconnect** uses `dropPlayer` with `METHOD_REMOVE`.
- Objective name `gs` + **14** hex (16-char limit).
- `ActionBarManager.pushSidebar`: always **getRaw** + embedded fallbacks; single MiniMessage parse in `FabricUiProvider`.
- **`sidebar:`** block added to default `messages_en.yml` (upgrade existing servers copy-on-reload).

## Verify
`tools/run_targeted_verification_257.ps1` — includes `toggle-stress-probe` (50+ command cycles) and `sidebar-format-probe` (native component colors, no raw tags).

## Owner
Install **2.3.257** jar only after backup; if crash persists, supply **crash-report** + `logs/latest.log` from the failing session (not pre-install 2.3.255 logs).