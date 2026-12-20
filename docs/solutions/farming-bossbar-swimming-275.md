# Farming boss bar + swimming Endurance (2.3.275)

## Farming: XP without boss bar

**Symptom:** Farming skill XP increases in menus but no XP boss bar on MAIN 2.3.274.

**Cause:** Crop fields often open a multi-break `Operation` when an adjacent same crop exists (`preparePreBreakSnapshot`). Awards use `addXpWithoutNotification` and should flush one `sendXpGainNotification` at settle. Settle could record `settleXpSum > 0` while `pendingNotification` stayed at zero (forwarded chain batch or aggregation gap), leaving the `else if (settleXpSum > 0)` branch that **never called UI**.

**Fix:** At settle, `uiXp = max(pendingNotification.xpGained(), settleXpSum)` drives a single `sendXpGainNotification` when no later batch consumes the notify (unchanged vein math).

**Verify:** Break crops in a multi-block field with boss bar enabled → one green FARMING boss bar per harvest burst; `/farming` XP matches bar `xp_gained`.

## Swimming: no Endurance XP

**Symptom:** Surface swim and underwater sprint-swim; Endurance (and bundled Agility `swim_per_meter`) show no XP.

**Causes (both apply):**

1. **Vanilla contract:** `minecraft:swim_one_cm` is *sprint-swimming* distance, not casual surface paddling ([Statistics wiki](https://minecraft.wiki/w/Statistics)).
2. **Dedicated server:** Like jumps before 2.3.x, client movement often **does not increment** `swim_one_cm` on the server without local credit.

**Fix:** `FabricSwimmingStatisticCredit` (end tick) awards `Stats.SWIM_ONE_CM` for horizontal movement while sprint-swimming in water (cap per tick). Existing `FabricStatisticXpHandler` + `sources/endurance.yml` / `agility.yml` unchanged (10 m minimum batch, `gain_period_ticks` poll).

**Requirements for XP (bundled defaults):**

| Setting | Value | Meaning |
|--------|-------|--------|
| `minimum_increase` | 1000 | 10 m swim credit per award step |
| `source.statistic.gain_period_ticks` | 12000 | ~10 min between polls (all statistic sources) |
| Movement | Sprint-swim in water | Ctrl+sprint while swimming / `isSwimming()` |

Surface non-sprint swim does not feed `swim_per_meter`; walking in water may still feed `walk_per_meter`.

**Verify:** Sprint-swim 10+ m, wait for statistic poll (or temporarily lower `gain_period_ticks` on a disposable server) → Endurance + Agility swim rows increase; boss bar on award.

## Disposable verification (2.3.275)

**JAR SHA-256:** `76C158713615EEE17C9790B50F0CB1570C3E76B9D8880A13F24919F1537E2448`

| Probe | Verdict | Notes |
|-------|---------|-------|
| `farming-crop-bossbar-probe` | PASS | Isolated wheat: XP + boss bar packets; adjacent row: `notifySum==rowGain` (single aggregate UI for deferred batch) |
| `swim-statistic-probe` | PASS | Bundled `gain_period_ticks=12000` asserted; disposable poll 40 ticks; server `swim_one_cm` credit + Endurance/Agility ≥ 6.0 per 10 m batch |
| `vein-xp-notification-probe` | PASS | Unchanged mining vein notify |
| `falling-tree-xp-probe` | See evidence | Re-run if `passAtLimit` boundary flickers |
| Death/sidebar/OH regressions | PASS | In `evidence/GraniteSkills-2.3.275/candidate-verification/` |

**Additional product fixes in 2.3.275:** break XP uses pre-break snapshot state (mature crop age) when the breaker event carries immature air/age-0 state; boss-bar capture hooks `FabricBossBarManager.send`.