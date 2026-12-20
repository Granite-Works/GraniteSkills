# Granite Skills — quick start (ship checklist)

Granite Skills by Granite Works. Repository: [https://github.com/Granite-Works/GraniteSkills](https://github.com/Granite-Works/GraniteSkills)

## Build the mod JAR

From the repository root:

```bat
.\gradlew.bat -PfabricOnly=true :fabric:build
```

Output: `fabric/build/libs/GraniteSkills-<version>.jar` (version from root `gradle.properties` → `projectVersion`).

GraniteLib is an external companion mod from [Granite-Works/Granite-Library](https://github.com/Granite-Works/Granite-Library). Build it first, or point Gradle at an existing jar with `-PgranitelibJar=<path>`, `libs/`, or a sibling `../Granite-Library` checkout.

## Install

1. Server: **Minecraft Java 26.3**, **Java 25**, **Fabric Loader ≥ 0.20.1**, **Fabric API**. **fabric-permissions-api** is bundled inside the jar.
2. Put the **GraniteSkills** JAR and the matching **GraniteLib** JAR in the server `mods/` folder. The Skills mod id is `graniteskills`.
3. Start once to generate `config/graniteskills/`.

## Permissions (production)

- Skill XP: `graniteskills.skill.<skillname>` (default **allow** if unset — tighten with LuckPerms Fabric).
- Commands: player commands such as `graniteskills.command.skills` follow the documented defaults; **`graniteskills.command.reload`** and **`graniteskills.command.save`** default **deny** until granted (ops / LuckPerms).

### Optional: statistic sources in YAML

Besides vanilla custom stats (`walk_one_cm`), Fabric accepts **`mined/minecraft:stone`**, **`used/minecraft:diamond_pickaxe`**, **`broken/...`**, **`picked_up/...`**, or **`custom/walk_one_cm`** (see `FabricStatisticXpHandler`).

## Commands

| Command | Purpose |
|--------|---------|
| `/graniteskills` or `/skills` `/sk` `/skill` | Main command tree and player skill menus |
| `/graniteskills version` | Version + data folder path |
| `/graniteskills skills` | Player skill levels summary |
| `/graniteskills reload` | Reload configs and skill data; refresh traits for online players |
| `/graniteskills save` | Flush loaded user profiles to disk |
| `/stats`, `/sources`, `/openmenu`, `/claimitems` | Player utility and menu commands |
| `/mana`, `/skilllevel`, `/backup`, `/preset`, `/storage`, `/profile`, `/transfer` | Admin / data commands |

After editing YAML under `config/graniteskills/`, run **`/graniteskills reload`** (or restart).

## What ships on Fabric

Fabric dedicated-server gameplay includes XP sources, traits, passive and mana abilities, GraniteLib menus, YAML or SQL storage, permissions, sidebar/boss bar, and placed-block tracking. Remaining Paper integrations and ledger items are listed in `fabric/PARITY_BACKLOG.md` and `fabric/FULL_COMPLETION_LEDGER.md`.

## Player guide (in-game)

For a plain-language walkthrough of skills, XP, mana abilities, commands, and permissions, see **`PLAYER_GUIDE.md`** in this folder.

## Support

If Gradle fails on `ExternalDependencyInstrumentingArtifactTransform`, see `fix-gradle-transforms-cache.cmd` in the repo root.
