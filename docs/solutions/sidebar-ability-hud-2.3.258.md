# Sidebar ability HUD (2.3.258–2.3.259)

## Problem
Owner on **2.3.256** reported unformatted sidebar and toggle instability. **2.3.257** hardened toggle/packets; layout still lacked agreed ability rows, Health/Mana labels, Smart hold during cooldown, and safe foreign-sidebar teardown.

## Fix (2.3.259 delta)
- **Hidden score numbers:** `ClientboundSetScorePacket` uses `net.minecraft.network.chat.numbers.BlankFormat`.
- **Display slot:** `FabricSidebarDisplayTracker` + outbound packet mixin; Granite skips SIDEBAR null/reclaim when `Owner.FOREIGN`.

## Fix (2.3.258)
- **Layout:** `GRANITE SKILLS` title; red **Health** and aqua **Mana** with values; optional spacer + per-ability rows from `ManaAbilityData` (`beginActive` ticks + independent `cooldown`).
- **Messages:** New `sidebar.spacer`, `sidebar.ability_active`, `sidebar.ability_ready` in bundled YAML; `ActionBarManager` + `SidebarManaAbilityRows` embed fallbacks when keys are missing (no manual `global.yml` merge).
- **Smart:** `SidebarManaAbilityRows.holdsSmartWindow` refreshes Smart window while any ability row is visible.
- **Ownership:** `FabricGraniteSidebarScoreboard` only sends `SetDisplayObjective(SIDEBAR, null)` when Granite previously bound the slot (`displayBound`); stale score lines reset on sync.

## Verify
`tools/run_targeted_verification_258.ps1` — 12 probes PASS + grindstone. New: `sidebar-ability-probe-src`.

## Deployment record
- **Owner MAIN:** **2.3.256** (explicit install) — toggle/unformatted sidebar reported; crash **unconfirmed**.
- **Frozen release line:** 2.3.255 artifact (not redeployed without owner request).
- **Candidate:** **2.3.259** — see `evidence/GraniteSkills-2.3.259/targeted-verification/runtime.txt` + `GraniteSkills_Review_2.3.259.zip`.