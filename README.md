# Granite Skills

**Granite Skills** is a skills, stats, and abilities mod for **Minecraft 26.3**, maintained by **[Granite Works](https://github.com/Granite-Works)**.

The Fabric dedicated-server mod id is `graniteskills`. Java packages stay `dev.granite.graniteskills`. Menus require the companion **[GraniteLib](https://github.com/Granite-Works/Granite-Library)** mod.

- Source: [https://github.com/Granite-Works/GraniteSkills](https://github.com/Granite-Works/GraniteSkills)
- Wiki: [https://github.com/Granite-Works/GraniteSkills/tree/main/wiki](https://github.com/Granite-Works/GraniteSkills/tree/main/wiki)
- Releases: [https://github.com/Granite-Works/GraniteSkills/releases](https://github.com/Granite-Works/GraniteSkills/releases)

## About

Granite Skills adds skills, stats, abilities, and other RPG features. It is configurable and intended for Fabric dedicated servers. Vanilla clients can join without installing the mod.

Features include:

- **Skills** — Gain skill XP by doing Minecraft tasks such as Farming or Mining.
- **Stats** — Leveling skills grants buffs such as extra health or damage.
- **Abilities** — Passive abilities and a mana system with activatable abilities.
- **Menus** — Inventory GUIs for skills, stats, sources, abilities, and leaderboards, served through GraniteLib.
- **Rewards** — Commands or items on level-up.
- **Loot** — Custom loot tables for fishing, blocks, and mobs.

This project is a **GPL-3.0** fork of [AuraSkills](https://github.com/Archy-X/AuraSkills) by Archyx. Shared game logic follows that upstream project. Granite Works maintains the Fabric port. Modified 2026.

## Requirements

- Minecraft **26.3**
- Fabric Loader **0.20.1** or newer
- Fabric API **0.166.2+26.3**
- Java **25**
- **GraniteLib** `0.2.0-alpha.23` or newer, installed as a separate mod

Config and player data live in `config/graniteskills/`.

## Building

Granite Skills compiles against a packaged GraniteLib jar from [Granite-Works/Granite-Library](https://github.com/Granite-Works/Granite-Library). Build that library first, then either place a sibling checkout at `../Granite-Library`, copy `granitelib-fabric-<granitelibVersion>.jar` into `libs/`, or pass `-PgranitelibJar=<path>`.

Fabric-only build (Windows):

```
.\gradlew.bat -PfabricOnly=true :fabric:build
```

Linux / macOS:

```
./gradlew -PfabricOnly=true :fabric:build
```

The Fabric jar is written to `fabric/build/libs/GraniteSkills-<version>.jar`. Install that jar and the matching GraniteLib jar in the server `mods/` folder.

A full multi-project build, including the Paper/Bukkit modules, is:

```
.\gradlew.bat clean build
```

## API

The developer API lives in the `api` module. Bukkit-specific API types live in `api-bukkit`.

```xml
<dependency>
    <groupId>dev.granite</groupId>
    <artifactId>graniteskills-api</artifactId>
    <version>2.3.276</version>
    <scope>provided</scope>
</dependency>
```

## License and credit

Granite Skills is licensed under the [GNU GPL v3](LICENSE.md). Original AuraSkills copyright and authorship remain with Archyx / AuraSkills. See `LICENSE.md` and the historical changelogs for upstream notices.

## Contributing

Please read the [contributing guide](CONTRIBUTING.md) before opening a pull request.
