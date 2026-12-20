# Mana ability reuse cooldown — 120s cap after scaling (2.3.254)

## Rule (owner-approved)

1. `raw = base_cooldown + cooldown_per_level × (level − 1)`
2. If `raw ≤ 0` → **0** (immediate reuse, e.g. Charged Shot)
3. Else `effective = min(120, raw)` — values **below** 120 are unchanged

Implemented in `ManaReuseCooldown.effectiveSeconds`; enforcement and error messages use `ManaAbilitySupplier.getCooldown` (ticks = seconds × 20).

## Bundled defaults (`mana_abilities.yml` v6)

| Ability | base | per level | L1 effective | Notes |
|---------|------|-----------|--------------|-------|
| Standard mana abilities | 200 | −5 | 120 (capped) | Crosses below cap at level **18** (115s) |
| `sharp_hook` | 2 | −0.1 | 2 | Naturally below cap |
| `charged_shot` | 0 | 0 | 0 | Immediate reuse |

## Existing server (`config/graniteskills/mana_abilities.yml`)

**Do not replace the whole file.** The cap applies in code to whatever `base_cooldown` / `cooldown_per_level` you already have.

To match bundled scaling after the 2.3.253 flat-120 mistake, restore per ability:

```yaml
base_cooldown: 200   # or your prior custom base
cooldown_per_level: -5
```

If you intentionally set `cooldown_per_level: 0`, only the base is used before the cap. Unrelated keys (mana costs, unlock, etc.) stay as-is.

## Verify

- Level 1 standard: **120s** reuse (capped)
- Level 18+: **115s, 110s, …** if scaling applies
- Sharp Hook / Charged Shot: unchanged short/zero behaviour
- In-game error text cooldown matches actual `setCooldown` ticks