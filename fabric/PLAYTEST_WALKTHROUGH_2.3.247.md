# Client walkthrough — GraniteSkills 2.3.247 + GraniteLib 0.2.0-alpha.23

Install **both** jars. Production server unchanged until you choose to deploy.

## 1. Rejoin hearts / max HP

1. Join with an account that has **earned stat levels** (e.g. HP from `/stats` or skill grind).
2. Note current **max hearts** and `/stats` values.
3. Disconnect and rejoin (try a **rapid** quit/rejoin within a few seconds).
4. **Pass:** Max hearts and `/stats` match step 2; only skill XP/levels should have looked unchanged before 2.3.246 — stats must **not** snap back to 20 HP.

## 2. Missing skills (15 in menu)

1. On an **existing** server, ensure `config/graniteskills/skills.yml` had `file_version: 1` or was missing endurance/sorcery/healing.
2. Update jars, **restart** (not just `/reload` for file merge).
3. Open `/skills` (or `/openmenu skills`).
4. **Pass:** **14–15** skills visible depending on your `enabled` flags (e.g. mining disabled → 14 icons). Custom names (e.g. farming title) preserved.

## 3. Agility jump XP

1. Survival, agility enabled, default jump source **interval 100**.
2. Perform **100+ real jumps** (no elytra; walking off ledges should not spam XP).
3. **Pass:** Agility XP increases in sensible steps (~once per 100 jumps).

## 4. Item give (operator)

1. As **op level 2+**: `/sk item give <player> <key>` where `<key>` is from `config/graniteskills/items.yml` (not `minecraft:diamond`).
2. Fill inventory and run give again.
3. **Pass:** Valid key delivers items; overflow goes to `/claimitems`.

## 5. Inventory Management + menus

1. Open skills/stats/sources menus with **Inventory Management** (or similar Container API mod) installed.
2. Use take-all / sort / side-inventory actions.
3. **Pass:** Menu icons stay put; nothing dupes into your inventory (alpha.23 display lock).