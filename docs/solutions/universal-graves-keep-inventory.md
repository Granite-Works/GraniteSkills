# Universal Graves 3.13.0 + `keepInventory=true`

## Problem

Death investigation treated **retained inventory** as possible evidence of incomplete death processing or Graves not running.

## Root cause (behavior, not a bug)

On death, `eu.pb4.graves.other.GraveUtils.createGrave` reads the **level** gamerule `KEEP_INVENTORY`. If true, it **returns without creating a grave** (no item transfer, no `LastGraveId`, no grave compass flow).

Owner MAIN has **keepInventory=true**. Production `config/universal-graves/config.json` does not override this.

## Fix (investigation)

- Reproduce with `keepInventory` **true** on disposable worlds (`/gamerule keepInventory true`).
- Do **not** change the rule on MAIN.
- Validate respawn/interaction failures using respawn state, logs, and probes — not inventory retention.

## Verify

- With keepInventory true: kill player → inventory still on player; no Graves creation message; no grave entity.
- With keepInventory false: same config → grave created per placement rules (unless blacklisted world / predicates).

**Staged profile:** `F:\gs-lifecycle-server\profiles\main-death-repro\` (Graves jar, Polymer, copied `config.json`).