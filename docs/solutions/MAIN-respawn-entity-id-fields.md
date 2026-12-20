# Respawn diag: entityId fields (Deskount 2.3.270 PASS)

Granite respawn snapshots use **Minecraft server-side entity identity**, not profile UUID.

| Field | Meaning |
|-------|---------|
| `uuid` | Player profile (stable across respawn) |
| `entityId` | Runtime network entity id (`ServerPlayer.getId()`), **reassigned** when vanilla replaces the player entity |
| `copy_from oldEntityId / newEntityId` | Fabric `ServerPlayerEvents.COPY_FROM`: transient ids during `PlayerList.respawn` while data is copied onto the replacement instance |
| `playerListRef` | `PlayerList.getPlayer(uuid).getId()` — id of the player object currently in the online list |
| `livePlayerRef` | `FabricPlayerEntityRefs.livePlayer` — online list entry with `isAlive()` (or bound user entity), also must be alive |

## Deskount 270 trace (`copy_from` 182 → 890, snapshot `entityId=182`)

Vanilla respawn briefly uses an internal replacement instance (logged **890** at `copy_from`). The **connection’s current `ServerPlayer`** after respawn can show a **different** network id (**182**) once the server finishes replacement and trait/HP sync — normal for this server version.

**Binding at success snapshot:** `fabricUser` bound to the same connection player (`182`), `livePlayerRef=182`, `alive=true`, `removed=false` — **consistent and healthy**.

The 182 vs 890 line does **not** contradict the owner PASS; it reflects **two logging hooks** (Fabric copy vs post-respawn subject) during one respawn tick.