# GraniteSkills bounded respawn diagnostics (2.3.269+)

Silent `latest.log` during the owner failure is **not** evidence of correct death/respawn processing. Use opt-in tracing below.

## Enable

**A — In-game or console (recommended on MAIN; no JVM edit)**

Ops level **2** or permission `graniteskills.command.respawndiag`:

```
/respawndiag on
/respawndiag status
/respawndiag off
```

Server **console** uses the same words **without** a leading slash, e.g. `respawndiag on`.

**Disable:** `respawndiag off` — stops runtime collection (`isEnabled()` becomes false unless a JVM/env flag is also set). No restart required.

**B — JVM (optional; not needed if using A)**

```
-Dgraniteskills.respawn.diag=true
```

Or env `GRANITESKILLS_RESPAWN_DIAG=1`. Optional: `-Dgraniteskills.respawn.diag.file=false` (logger only).

## Output files

| File | When |
|------|------|
| `logs/graniteskills-respawn-diag.log` | Append-only event timeline (death, respawn request, rebind, bounded outbound packets) |
| `logs/graniteskills-respawn-snapshot-<player>.txt` | Written by `/respawndiag snapshot` while broken **before** reconnect |

Logger category: `GraniteSkills/RespawnDiag` (also mirrors key lines).

## Snapshot while broken

While the player is on the **death screen** they cannot chat. Use **server console** (verified):

```
respawndiag snapshot <PlayerName>
```

If the player is alive and has op: `/respawndiag snapshot` or `/respawndiag snapshot <name>`.

## Owner test sequence (disposable clone, `keepInventory` **true**)

1. Start server with `-Dgraniteskills.respawn.diag=true` and MAIN-matched profile (`profiles/main-death-repro`).
2. Confirm `/gamerule keepInventory true` in the test dimension (do **not** change MAIN).
3. `/respawndiag on` — confirm chat shows log path.
4. Reproduce: combat → low HP → elytra + firework → fatal wall impact.
5. Click **Respawn once** (capture failure); do **not** reconnect yet.
6. `/respawndiag snapshot`
7. If still broken, optionally use secondary-menu respawn; `/respawndiag snapshot` again.
8. Send `logs/graniteskills-respawn-diag.log` and snapshot file(s).

## What is logged (bounded)

- Fatal/dying `hurtServer`, `die` enter/exit, Fabric `ALLOW_DEATH` / `AFTER_DEATH`
- Client **PERFORM_RESPAWN** client command enter/exit
- `ServerPlayer.respawn()` enter/exit, `COPY_FROM`, Granite `respawn_rebind`, `refresh_online_user`, Revival/HP trait health changes
- Outbound packets for ~90s after death: names matching Respawn/Health/EntityEvent/PlayerInfo (not all traffic)

No per-tick spam.