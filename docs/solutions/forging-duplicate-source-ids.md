# Forging menu duplicate anvil rows

## Symptom

Forging **Sources** shows two similar icons; one label is a raw message key like `sources.anvil.combine_weapon`.

## Root cause

Disk `sources/forging.yml` (or enchanting) can retain **legacy** anvil keys (`combine_weapon`, …) beside bundled **`combine_weapon_per_level`**. Both deserialize as separate `XpSource` rows. Legacy keys have no `messages_en.yml` entry, so `Source.getDisplayName` returns the unresolved path.

## Fix (2.3.251)

- `SourceLegacyAnvilIds` maps legacy → canonical keys.
- Loader **skips** legacy rows when the canonical key is also present.
- `file_version: 1` migration on forging/enchanting removes legacy nodes when canonical exists.
- Display fallbacks resolve legacy labels via canonical message keys.

## Verify

Clean install + upgrade from a copy with legacy keys: `/sources` forging shows one row per anvil combine type; anvil combine XP event fires once per repair cost level (`xp-anvil-probe`, manual combine).