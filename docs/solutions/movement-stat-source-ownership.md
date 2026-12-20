# Movement statistic sources (Agility + Endurance)

## Bundled defaults (2.3.251)

| Source key | Vanilla stat | Agility XP | Endurance XP |
|------------|--------------|------------|----------------|
| `walk_per_meter` | `walk_one_cm` | 0.2 / m | 0.2 / m |
| `sprint_per_meter` | `sprint_one_cm` | 0.06 / m | 0.06 / m |
| `swim_per_meter` | `swim_one_cm` | 0.6 / m | 0.6 / m |

Agility also owns `jump_per_100` (jumping handler) and `fall_damage` (damage type). Endurance owns no jump/fall sources in the bundled files.

## XP routing

`FabricStatisticXpHandler` awards each loaded `StatisticXpSource` to the **skill that owns that file entry**. The same vanilla statistic therefore grants **both** Agility and Endurance XP when both definitions are enabled (default bundled behaviour).

## Gameplay contract

This matches legacy AuraSkills-style presets where movement stats appeared under multiple skills until admins disable one copy (`xp: 0` or remove the source from `sources/agility.yml` or `sources/endurance.yml`). **No default change** in 2.3.251 — customise per server rather than assuming a single skill owns walking/sprinting/swimming.

## Menu listing

Both skills’ `/sources` menus list the movement rows when those sources load for that skill. That is expected with bundled defaults, not a duplicate-ID bug.