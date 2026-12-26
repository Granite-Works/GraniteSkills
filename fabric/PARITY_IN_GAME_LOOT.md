# In-game checks: loot parity batch

Run on a **dedicated Fabric server** with a jar built from the branch under test (replace version as needed). Record outcome in a short note (date, jar name, PASS/FAIL per scenario) before **push** or **merge**.

**Prereqs**

- Skill levels / traits high enough to see effects (or temporarily boost Double Drop / Luck in admin).
- `loot.directly_to_inventory` known (default affects delivery path).
- Optional: minimal `config/graniteskills/loot/mob.yml` with one pool, `mobs: [zombie]`, and a cheap item entry.

## Mob loot (`loot/mob.yml`)

| # | Steps | Expected |
|---|--------|----------|
| M1 | Kill a mob **in** the `mobs:` list (e.g. zombie) as survival player | Bonus item from pool can drop (RNG; repeat or raise pool chance for test) |
| M2 | Kill a mob **not** in any pool’s `mobs:` list | No bonus from that pool |
| M3 | Kill in creative (if `disable_in_creative_mode` true) | No mob-table loot |
| M4 | Reload loot / restart after editing `mob.yml` | New config respected |

## Enchanted skill loot

| # | Steps | Expected |
|---|--------|----------|
| E1 | Add a skill-loot entry with `enchantments:` (e.g. `sharpness 1`) | Rolled item has enchant on drop |
| E2 | Entry with `damage: 0.5` on a damageable item | Item drops with wear |

## Double Drop trait

| # | Steps | Expected |
|---|--------|----------|
| D1 | Break **player-placed** stone with Double Drop enabled | **No** duplicate (still 1× drops) |
| D2 | Break **natural** stone, no silk touch, trait triggers | Extra duplicate drops |
| D3 | Natural **stone** with **silk touch** | Duplicate is stone block, not cobble |
| D4 | Natural **grass block** with silk touch | Duplicate is grass block |
| D5 | Break sand/gravel/dirt (whitelist) | Same rules as Paper whitelist; non-whitelist (e.g. oak log) does **not** double |

## Loot drop hook (smoke)

| # | Steps | Expected |
|---|--------|----------|
| H1 | If you register a test `FabricLootDropHook` listener that cancels LUCK_DOUBLE_DROP | Duplicate suppressed when cancelled |

## Build artifact

```powershell
.\gradlew.bat :fabric:build -PfabricOnly=true
# Copy fabric\build\libs\GraniteSkills-<version>.jar to server mods\
```

Default evidence location (optional): `F:\gs-lifecycle-server\loot-parity-probe-result.txt` or a line in `fabric/FULL_COMPLETION_LEDGER.md`.