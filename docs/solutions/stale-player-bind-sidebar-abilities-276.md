# Stale FabricUser bind: missing sidebar + silent mana abilities (2.3.276)

## Installed baseline (investigation)

Owner Apex pack on Desktop mods: **GraniteSkills 2.3.274** SHA-256 `BA4CC1E67D3337D8BE1C4ED70A8DEC30CC39F52CF71585C82303697360A465C1` (not assumed 275). Disposable harness had 2.3.275 separately.

## Symptoms (owner)

- Granite sidebar sometimes missing; `/toggle` (including Always) does not show it while affected.
- `/sk` / `/skills` menus still open.
- Right-click mana abilities fail in the same window.
- Reconnect inconsistently restores both.

## Demonstrated cause (not hypothesis)

| Path | Player resolution |
|------|-------------------|
| Menus | Command `ServerPlayer` + `getUser(uuid)` |
| Sidebar / `/toggle` refresh / ability **messages** | `FabricUser.getPlayer(user)` → **cached `player` field only** |
| Ability **input** (UseBlock / ready) | Event `ServerPlayer` + `getUser(uuid)` — **not** gated by sidebar mode |

`FabricUser.getPlayer` returned a **stale** bound entity after respawn / fast reconnect / async `StorageProvider.load` replacing the User with a `FabricPlayerRef` captured earlier. Packets and `sendMessage` / `sendAbilityMessage` targeted the detached connection → no sidebar, no ready/NOT_READY feedback. Menus kept working. Sidebar Off / Smart / FOREIGN ownership did **not** block `ManaAbilityLifecycle.markReady` (verified by probe).

Async load `onUserLoad` previously called `FabricUser.getPlayer` without `refreshOnlineUser`, so a replaced User could keep the stale bind through the first sidebar refresh.

## Fix (2.3.276)

1. `FabricBoundPlayerResolve` + `FabricUser.getPlayer` / messages / world: prefer `PlayerList` live player; heal bind; never send UI to a detached entity.
2. `FabricSidebarLifecycle` onUserLoad + JOIN: `refreshOnlineUser` before sidebar refresh.
3. `/gsdiag snapshot [player]` — opt-in named-player report (bound vs live, idle mode, display owner, mana ready/cooldown) to console + `logs/graniteskills-session-diag-<name>.txt`. No profile reset / scoreboard takeover.
4. Probe `session-bind-probe`: stale bind heals; readiness survives sidebar Off.

## Collection (if still needed on MAIN before promote)

While **affected**, before reconnect:

1. `/toggle status` — note `idle_mode`.
2. OP: `/gsdiag snapshot <player>` — save the file + `[SessionDiag]` log block.
3. Optionally `/respawndiag on` then `/respawndiag snapshot <player>` for entity-id comparison.
4. Do **not** reset profile; do not treat Always/reconnect as the fix.

Look for `boundStale=true` or `boundRawSameAsSubject=false` with `listedSameAsSubject=true`.

## Verify

**Candidate JAR SHA-256:** `E73957574A0CDE83728B11EAAB1730486EF7AD264E4352F9E266D0391FEE924F`

- `FabricBoundPlayerResolveTest`
- Disposable **PASS:** `session-bind-probe`, `death-respawn-probe`, `trait-regen-death-probe`, `sidebar-dual-always-probe`, `toggle-probe`
- Owner: affected window should not recur after 2.3.276; menus remain independent of sidebar ownership. Apex MAIN not auto-updated.
