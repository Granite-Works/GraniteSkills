# Fabric Granite Skills — remaining parity backlog

This file tracks Paper/plugin behavior that is still missing, thinner, or intentionally out of scope on Fabric. It is **not** a claim that the Fabric core is unfinished.

Current architecture: Minecraft **26.3**, Java **25**, Loader **0.20.1**, Fabric API **0.166.2+26.3**, menus via **GraniteLib**. See `FABRIC_PORT_HANDOFF.md` and `fabric/FULL_COMPLETION_LEDGER.md`.

The whole-product ledger remains **INCOMPLETE**. Do not treat this backlog as a release sign-off.

The prioritized, evidence-linked gap list is `fabric/PARITY_MATRIX.md`; it supersedes this file where they disagree.

## Already implemented on Fabric

These items used to be listed as missing or stubbed. Live code now has them:

- **Menus:** GraniteLib `GraniteLoadedMenuRegistry` through `FabricGraniteLibMenuBridge`. Built-in skills/stats/sources/abilities/leaderboard/claim menus. `FabricMenuHelper` resolves menu templates.
- **Commands:** full Brigadier suite rooted at `/graniteskills`, `/skills`, `/sk`, `/skill`, plus stats, menus, sources, storage, backup, preset, profile, transfer, mana, skill level, diagnostics, and per-skill shortcuts.
- **Traits:** `FabricTraitManager` registers trait implementations.
- **Passive abilities:** `FabricAbilityManager`.
- **Mana abilities:** Terraform, Charged Shot, timer abilities, Absorption, Replenish, Speed Mine, Treecapitator, Lightning Blade, Sharp Hook.
- **Loot:** `FabricLootManager` is a real loot manager.
- **Placed-block tracking:** `FabricPlacedBlocks` is used by block break, multi-break, Treecapitator, and related `check_replace` attribution.
- **Items/modifiers:** `FabricItemRegistry` and `FabricModifierManager` exist. Paper NBT parity is still incomplete in places.
- **Boss bar / sidebar / action bar:** `FabricBossBarManager`, `FabricSidebarLifecycle`, and action-bar idle modes are present.
- **Permissions:** `fabric-permissions-api` is bundled.

## Integrations still out of Fabric scope

- **WorldGuard / regions** — no region-flag integration.
- **Vault / economy hooks** — no Fabric economy provider.
- **PlaceholderAPI** — not applicable; menu placeholders are expanded locally.
- **LuckPerms** — optional production permission provider; not required for default skill XP nodes.
- **ProtocolLib** — not needed. Paper used it only to pause the action bar while other plugins write there; Fabric does this natively in `FabricActionBarYieldPackets`.
- **MythicMobs, Slimefun, Towny, Nexo, hologram plugins** — not integrated. Damage-hologram config keys exist without a Fabric runtime hook.

## Remaining gameplay / parity gaps

- **Bukkit block metadata** such as `fertilized` / `filledManually` may still differ from Paper.
- **World names** — overworld maps to `world`; other dimensions use registry paths. Host folder names can still differ from Paper.
- **Item/NBT** — Fabric item registry and modifiers are live, but full Paper NBT/item-pipeline parity is not complete.
- **Statistic sources** — custom and typed keys are supported; some mob-kill / damage-dealt style stats may still be unmapped.
- **Jumping / damage edge cases** — handlers exist; Paper event parity is not exact.
- **Geyser / Floodgate / Bedrock** — ledger still lists these as blocked or deferred.
- **Production mod-pack acceptance** — still an open ledger item.

## API surface

`GraniteSkillsBukkit` / `api-bukkit` are not registered on Fabric. Bukkit events are not fired. Other Fabric mods listen through `dev.granite.graniteskills.fabric.FabricSkillsListeners`.

Mod id, packages, `config/graniteskills`, permission nodes, and NBT roots stay `graniteskills` / `GraniteSkills`.

## Build note

Fabric-only:

```bat
.\gradlew.bat -PfabricOnly=true :fabric:build
```

GraniteLib is an external jar from [Granite-Works/Granite-Library](https://github.com/Granite-Works/Granite-Library). `-PfabricOnly=true` loads `api`, `common`, and `fabric` only.

Full multi-project build still includes `bukkit` and `api-bukkit`.
