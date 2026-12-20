# Audit: Granite vs vanilla Minecraft XP on death (code, 2026-11-22)

**Scope:** Fabric **GraniteSkills** sources in this repo. **No MAIN settings changed.** **No Granite config changes recommended** for this audit.

## Executive summary

| Vanilla XP on player death | Granite interference? |
|------------------------------|----------------------|
| Level/point **loss**, orb **drops**, `keepInventory` behavior | **No** — no mixin or handler replaces or blocks vanilla death XP handling |
| Configurable Granite **skill** XP (`on_death.reset_*`) | **Yes, only when enabled** — affects `User` skill progress, **not** `player.experienceLevel` / totals |
| Trait **experience bonus** on `giveExperiencePoints` | **Indirect** — scales any orb grant path that calls `giveExperiencePoints`; does **not** run on vanilla death **deduction** |
| Universal Graves / other mods | **Out of Granite** — see `universal-graves-keep-inventory.md` |

## Vanilla expectation on MAIN (`keepInventory=true`)

- **Inventory:** retained by gamerule (vanilla).
- **Graves:** Universal Graves **does not create a grave** when `keepInventory` is true — grave-backed XP storage does not run; vanilla death XP rules still apply to the player entity.
- Granite does **not** read or override `keepInventory`.

## Granite code touching death (players)

| Component | Effect on vanilla XP |
|-----------|----------------------|
| `FabricPlayerDeathReset` | **None.** `ServerLivingEntityEvents.AFTER_DEATH` for `ServerPlayer` only; if `on_death.reset_skills` / `on_death.reset_xp` → `User.resetSkill` / `User.setSkillXp`. **Default config: both false.** |
| `LivingEntityRespawnDiagMixin` | **None** (opt-in diag logging on `die` when `-Dgraniteskills.respawn.diag=true`) |
| `FabricRespawnDiagnosticHooks` | **None** (diag lines on death) |
| `FabricEntityKillHandler.AFTER_DEATH` | **Early return for `ServerPlayer`** — no skill/vanilla logic on player corpses |

## Granite code touching vanilla XP (not death-specific)

| Component | When it runs | Death relevance |
|-----------|--------------|-----------------|
| `ServerPlayerExperienceBonusMixin` | Scales amount in `ServerPlayer.giveExperiencePoints` via `FabricExperienceBonus` | Only if something calls `giveExperiencePoints` after death (unusual for loss); **no hook on XP removal** |
| `FabricEnchantingAbilities.onSkillXp` (XP Convert) | When **Granite skill XP** is gained | Does not fire on death by itself |
| `FabricEnchantingAbilities.onKill` (XP Warrior) | Killer bonus on **mob** `getExperienceReward` | Not player death |
| `FabricForgingAbilities` / Disenchanter | `ExperienceOrb.award` on grindstone use | Not death |
| `FabricEnchantingAbilities` Enchanter / drop XP | Enchanting flows | Not death |

No fabric mixin was found on: `dropExperience`, player death loot, experience orb spawning from player death, or `keepInventory` checks.

## `on_death` Granite settings (unchanged for audit)

From default `common/src/main/resources/config.yml`:

```yaml
on_death:
  reset_skills: false
  reset_xp: false
  reset_xp_ratio: 0
```

When `reset_xp: true`, only **per-skill Granite bar XP** is scaled/cleared (`ON_DEATH_RESET_XP_RATIO`). This is **independent** of Minecraft enchantment/level XP.

## Conclusion for owners

1. **Validated respawn on 2.3.270** does not depend on Granite overriding vanilla XP retention.
2. To verify MAIN behavior: confirm effective `gamerule keepInventory` in the death dimension, Graves config when graves are skipped, and owner `on_death.*` in live `config.yml` (skill reset only).
3. If vanilla XP feels wrong with `keepInventory=true`, investigate **vanilla + Graves** first; Granite has **no code path** that strips or preserves vanilla XP on player death.

**Related:** `death-respawn-incident-MAIN.md`, `universal-graves-keep-inventory.md`, `MAIN-respawn-entity-id-fields.md`.