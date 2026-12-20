# Fabric Granite Skills — handoff

This is the current handoff for **Granite Skills** by **Granite Works** on **Minecraft 26.3**.

| Item | Value |
|------|--------|
| Product | Granite Skills |
| Organization | Granite Works |
| Repository | [https://github.com/Granite-Works/GraniteSkills](https://github.com/Granite-Works/GraniteSkills) |
| Companion library | [GraniteLib](https://github.com/Granite-Works/Granite-Library) |
| Mod id | `graniteskills` (do not rename) |
| Java packages | `dev.granite.graniteskills.*` (do not rename) |
| Minecraft | 26.3 |
| Fabric Loader | 0.20.1 |
| Fabric API | 0.166.2+26.3 |
| Java | 25 |
| Loom | 1.20.0-alpha.31 |
| Gradle | 9.9.1 |
| Mappings | Unobfuscated Mojang names (`fabric.loom.disableObfuscation=true`) |

Companion docs: `DEV_TESTING.md`, `fabric/FABRIC_QUICKSTART.md`, `fabric/PARITY_BACKLOG.md`, `fabric/FULL_COMPLETION_LEDGER.md`.

The completion ledger is the status source of truth. This handoff describes live wiring.

---

## 1. Product shape

Granite Skills is a **server-side Fabric dedicated-server mod**. Vanilla clients can join. Shared gameplay logic lives in `common`. The Fabric module supplies events, mixins, Brigadier commands, storage paths, permissions, and UI providers.

Shipping units:

- `fabric/build/libs/GraniteSkills-<version>.jar`
- a **separate** `granitelib-fabric-<granitelibVersion>.jar`

`api` and `common` are Jar-in-Jar inside the Skills jar. GraniteLib is **not** nested. Adventure/Kyori 4.25.0 is shaded to `dev.granite.graniteskills.shaded.kyori` so it can coexist with Geyser Adventure 5.

Paper/Bukkit modules (`bukkit`, `api-bukkit`) remain in the default Gradle graph as the historical feature baseline. `-PfabricOnly=true` loads only `api`, `common`, and `fabric`.

Config and player data: `config/graniteskills/`.

Legacy AuraSkills / AureliumSkills names are migration aliases only. Runtime ids, permissions, SQL tables, and resource paths use `graniteskills`.

---

## 2. Bootstrap

1. `fabric/src/main/resources/fabric.mod.json` server entrypoint: `dev.granite.graniteskills.fabric.FabricGraniteSkillsMod`.
2. `onInitializeServer()` registers early commands, then on `SERVER_STARTING` constructs `FabricGraniteSkills` and calls `enable()`.
3. `FabricGraniteSkills` implements `GraniteSkillsPlugin`. It loads config, storage, migrations, UI, rewards, traits, abilities, mana, menus, and player lifecycle.
4. `SERVER_STOPPING` calls `disable()` and flushes placed-block state.

`fabric-permissions-api` is bundled. Skill XP nodes `graniteskills.skill.<skill>` default **allow** if unset. Admin commands such as reload/save default **deny**. Production servers should use LuckPerms Fabric or another permission provider.

---

## 3. Gameplay wiring

`FabricLevelManager` registers Fabric handlers for block break, entity kill, combat, statistics, jumping, and related sources.

Mixin-driven levelers include fishing (`FishingBobberEntityMixin`), consume, potions, anvil, grindstone, enchanting, and brewing. Mixin config: `fabric/src/main/resources/graniteskills.mixins.json`.

Live Fabric managers, not stubs:

- `FabricTraitManager` — trait implementations
- `FabricAbilityManager` — passive abilities
- mana abilities including Terraform, Charged Shot, timer abilities, Absorption, Replenish, Speed Mine, Treecapitator, Lightning Blade, Sharp Hook
- `FabricLootManager` — loot tables
- `FabricItemRegistry` and `FabricModifierManager` — item/modifier pipeline; Paper NBT parity is still incomplete in places
- `FabricPlacedBlocks` — placed-block tracking used by break, multi-break, Treecapitator, and related XP attribution

Anti-AFK checks from `common` are polled by `FabricAntiAfkManager`.

---

## 4. Menus, commands, UI, storage

Menus go through `FabricGraniteLibMenuBridge` → GraniteLib `GraniteLoadedMenuRegistry` → template support and `*MenuGui` classes. Built-in menus include skills, stats, level progression, stat info, sources, abilities, leaderboard, and unclaimed items. The old Slate Fabric skeleton is gone; GraniteLib is the menu framework.

Commands are Brigadier. Roots include `/graniteskills`, `/skills`, `/sk`, `/skill`, plus `/stats`, `/openmenu`, `/claimitems`, `/sources`, `/backup`, `/preset`, `/storage`, `/profile`, `/transfer`, `/mana`, `/skilllevel`, `/xpdiag`, `/gsdiag`, leaderboards, and per-skill shortcuts.

UI:

- XP boss bar: `FabricBossBarManager`
- Sidebar: `FabricSidebarLifecycle` + `GraniteSidebarContent`
- Action bar idle modes and `/toggle` / `/abtoggle`

Storage: YAML by default, optional MySQL with `graniteskills_*` tables. `sql.migrate_legacy_tables` remains the opt-in rename path for old `auraskills_*` / `aureliumskills_*` tables.

---

## 5. Build and run

Build GraniteLib first from [Granite-Works/Granite-Library](https://github.com/Granite-Works/Granite-Library), or point Gradle at an existing jar with `-PgranitelibJar=<path>`, `GRANITELIB_JAR`, `libs/`, or a sibling `../Granite-Library` checkout.

```bat
.\gradlew.bat -PfabricOnly=true :fabric:build
.\gradlew.bat -PfabricOnly=true :fabric:runServer
.\gradlew.bat -PfabricOnly=true :fabric:test
```

`-PfabricOnly=true` does **not** load an in-tree GraniteLib module. GraniteLib is an external dependency.

See `DEV_TESTING.md` for the local server/client loop and `fabric/FABRIC_QUICKSTART.md` for install.

---

## 6. What is still not Fabric-complete

These are remaining gaps, not missing core wiring:

- Bukkit plugin events and `api-bukkit` are not registered on Fabric. Other Fabric mods use `FabricSkillsListeners`.
- Paper soft-depends such as WorldGuard, Vault, PlaceholderAPI, MythicMobs, ProtocolLib, and hologram plugins are out of current Fabric scope.
- Geyser / Floodgate / Bedrock acceptance and production mod-pack acceptance remain ledger items.
- Some Paper item/NBT and world-name edge cases may still differ.

Do not treat historical 1.21.11 notes about Yarn, Java 21, no-op trait/ability/loot managers, or Slate menus as current.
