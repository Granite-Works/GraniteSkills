# Menu function parity (Fabric vs Paper)

**Goal:** Same **actions and information** as Paper menus. **Not in scope:** Slate YAML layout engine, custom menu sizes, `menu.reload()` mid-session (classic menu layer — last).

**QoL kept on Fabric:** 6×9 hub shortcuts, snake level path, disk template overrides, tooltips/quiet fillers.

## Menus to verify (in-game)

| Menu | Open path | Function checks |
|------|-----------|-----------------|
| `skills` | `/skills` or hub | Each skill opens progression; disabled skills respect config; jobs line only if jobs enabled |
| `stats` | Hub → stats | Each stat opens `stat_info`; paging works |
| `stat_info` | From stats | Shows level + modifier breakdown (matches Paper facts, layout may differ) |
| `level_progression` | From skill card | Rewards claimable; locked/unlocked states; mana/ability nodes |
| `sources` | Per skill | Lists sources; sort if offered; paging |
| `abilities` | Per skill | Passive + mana abilities; descriptions with placeholders |
| `leaderboard` | Hub / `openmenu` | Modes (skill / average / power); paging; **player heads** on rows |
| `unclaimed_items` | `/claimitems` | Claim / claim all |

## Known gaps (from `PARITY_MATRIX.md` P3)

1. `/skills openmenu` — Paper opens any registered Slate id; Fabric supports **built-in** ids via literals and `openmenu <menu_name> …` (not custom Slate menus).
2. `sources` — no Slate `use_track` / mid-session reload (`sorter` lore matches Paper).
3. Row 26 — deeper menu strings still `en_us.json`/literals vs Paper `messages_*.yml` (hub rows localized this batch).
4. Skill/stats hub layout differs; **info** on cards must match Paper.

## Ship gate

Same as `PARITY_EXECUTION.md`: local Gradle, **in-game menu checklist** PASS, then push; merge after CI green.