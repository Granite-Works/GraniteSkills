# MAIN death/respawn failure — trace analysis (GraniteSkills 2.3.269)

**Source:** Owner capture 2026-11-22, Deskount (`dddc6aaa-43f5-4203-9eb9-467880fb3cf5`), fall death on MAIN with `keepInventory=true`. Candidate **2.3.269** did **not** fix the incident.

Archived copies: `F:\gs-lifecycle-server\evidence\MAIN-failure-269-analysis/` (diag log + snapshot).

---

## Event sequence (from `graniteskills-respawn-diag.log`)

| Step | Tick | Evidence | Notes |
|------|------|----------|--------|
| 1. Fatal damage | 4039 | `allow_death_enter`, `after_death`, `hurt_fatal_or_dying` — fall 72, health 0, `deadOrDying=true` | Death path entered |
| 2. Death packets | 4039 | `SetEntityData`, `EntityEvent`, `SetHealth` at health 0 / `deadOrDying=true` | Normal client sync |
| 3. **First inconsistency** | **4040** | `SetHealth` **0.26**, **`deadOrDying=false`** — **same entityId=1564** | **No** `die_enter`/`die_exit`, **no** `player_list_respawn_*`, **no** Granite `respawn_rebind` |
| 4. Continued “regen” | 4060–5260+ | `SetHealth` every **~20 ticks**, +~0.26/step, `deadOrDying=false` | Matches Granite **saturation/hunger regen trait** server tick (`tick % 20 == 0`) |
| 5. Respawn click | 4307 | `respawn_client_command_enter/exit` `PERFORM_RESPAWN` (duplicate enter) | **No** `player_list_respawn_enter` — vanilla respawn **never ran** |
| 6. Broken snapshot | 4571 | See below | |

### Snapshot (`graniteskills-respawn-snapshot-Deskount.txt`)

- `health=7.02` `maxHealth=22.8`
- `deadOrDying=false` **`alive=false`**
- **`removed=true`** `pose=FALL_FLYING`
- `connection=present`, `playerListRef=1564 sameAsSubject=true`
- `fabricUser` bound to same entityId
- **`livePlayerRef=null`** — `FabricPlayerEntityRefs.livePlayer` requires `isAlive()`; listed player is **not** alive

---

## First demonstrated inconsistency

**One server tick after fatal death (4039 → 4040):** the server sends **positive health** and **`deadOrDying=false`** while keeping the **same** `entityId`, **without** `LivingEntity.die()` completion (`die_enter`/`die_exit` absent), **without** `PlayerList.respawn`, and **without** entity replacement.

This is **not** “stale player after successful respawn.” It is **death flow interrupted** followed by a **non-respawn ghost** (removed entity, open connection, regen climbing HP).

---

## Observed facts vs hypotheses

| Observed (log-backed) | Not established |
|----------------------|-----------------|
| Regen-shaped heal at tick **4040** (`4040 % 20 == 0`) | Exact bonus value on Deskount’s profile (likely saturation-regen trait level **≈0.26**) |
| `PERFORM_RESPAWN` handled at packet layer, **no** `PlayerList.respawn` | Which other mod, if any, blocked `die()` (no `die_enter`) |
| Ghost state: `removed=true`, `alive=false`, regen continues | Client-side-only symptoms |
| Disposable 269 PASS — regen may be lower/absent on probe profile | Player-specific data as sole cause (needs 270 retest) |

**Working hypothesis (Granite, code-backed):** `FabricHealthRegenTraits.tickPlayer` runs every 20 ticks for all listed players **without** checking `isDeadOrDying()` / zero health. Healing **`0 → 0.26`** on tick 4040 can **abort** vanilla death completion, so **Respawn** never calls `PlayerList.respawn`. Deskount’s high max HP (22.8) + regen traits matches MAIN; minimal disposable profiles often differ.

**Retracted:** “Stale `ServerPlayer` after respawn” as **confirmed** root cause — **no respawn occurred** in this trace.

---

## Diagnostics limits

- Does not log **other mods’** death handlers or `die()` cancellations.
- Does not log **vanilla** internal `die()` if mixin never entered (suggests death never reached `die()`, not that mixin failed silently).
- Packet filter does not include every packet type; absence of `ClientboundRespawnPacket` is consistent with **no** respawn, not proof client never needed one.

---

## Fix (2.3.270)

Guard `FabricHealthRegenTraits` so tick/heal **no-op** when `!isAlive()`, `isDeadOrDying()`, or `health <= 0`.

**Verify locally:** `death-respawn-probe`, `join-refresh-probe`; owner retest on MAIN only after jar handoff — **not** repeating identical 269 test.

See `MAIN_CONTROLLED_TEST_269_HANDOFF.md` for rollback; new candidate SHA recorded after build in `profiles/main-controlled-test-269/`.