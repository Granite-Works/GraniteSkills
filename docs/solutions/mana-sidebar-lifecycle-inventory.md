# Mana ability sidebar lifecycle inventory (Fabric)

| Mana ability | Readied (80t) | Active duration | Cooldown after use | Instant (no readied row) |
|--------------|---------------|-----------------|--------------------|---------------------------|
| REPLENISH | yes | `getValue*20` ticks | yes | no |
| TREECAPITATOR | yes | `getValue*20` | yes | no |
| SPEED_MINE | yes | `getValue*20` | yes | no |
| SHARP_HOOK | no | ≤1t | yes | yes |
| TERRAFORM | yes | `getValue*20` | yes | no |
| CHARGED_SHOT | no | 0 | yes | yes |
| ABSORPTION | yes | `getValue*20` | yes | no |
| LIGHTNING_BLADE | yes | `getValue*20` | yes | no |

Sidebar rows use `ManaAbilityData.readyTicksRemaining`, `activeTicksRemaining`, and `cooldown` only — no per-ability UI code.

Disposable proof: `sidebar-ability-lifecycle-probe` (Speed Mine tryReady → tryActivate → stop), `sidebar-format-probe` (❤/✦), `sidebar-foreign-display-probe`, prior toggle/layout matrix.