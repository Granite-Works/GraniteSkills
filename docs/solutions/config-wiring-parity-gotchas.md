# Config-wiring parity batch: gotchas

## `Player#playSound` is not heard by that player

**Problem:** the Fabric level-up sound used `player.playSound(SoundEvents.PLAYER_LEVELUP, 1f, 0.5f)`.
**Root cause:** in 26.3 `ServerPlayer` does not override `Player#playSound(SoundEvent, float, float)`, which calls
`level().playSound(this, ...)`. On the server the entity argument is the *excluded* listener, so everyone nearby
hears it except the player who leveled up. Paper's `player.playSound(location, ...)` is player-only.
**Fix:** send `new ClientboundSoundPacket(holder, source, x, y, z, volume, pitch, seed)` on `player.connection`
(`FabricLevelManager#playTo`). Config names resolve through `FabricSoundNames` (Bukkit enum or registry id).
**Verify:** `FabricSoundNamesTest`; in-game, level up with `leveler.sound.enabled: true` and hear it yourself.

## Thousands of "Line contains carriage return" checkstyle errors on Windows

**Problem:** after a branch switch, local checkstyle fails on files nobody edited; `git status` is clean.
**Root cause:** system `core.autocrlf=true` checked files out as CRLF even though `.gitattributes` says
`eol=lf`; git's stat cache hides it. New files written by agent tools can also be CRLF.
**Fix:** for every `git ls-files --eol` entry with `w/crlf` (excluding `eol=crlf` attrs like `*.bat`), rewrite the
working file with LF; then `git add -u` (or `git update-index --really-refresh`) to clear stat-only `M` entries.
Content equals the index, so no real diff appears. Convert new untracked files the same way before checkstyle.
**Verify:** `git ls-files --eol | Select-String 'w/crlf' | Select-String -NotMatch 'eol=crlf'` is empty and
`git diff --shortstat` lists only intended files.
