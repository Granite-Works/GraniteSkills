# Death/respawn comparison verdict (disposable) — 2026-11-22

## Results (archived)

| Run | GraniteSkills | keepInventory | Outcome | Evidence |
|-----|---------------|---------------|---------|----------|
| Scoped (earlier) | 2.3.269 | false (diag) | PASS | `F:\gs-lifecycle-server\evidence\GraniteSkills-2.3.269\owner-repro-success-2026-11-22\` |
| Phase 1 | 2.3.269 | true (owner) | PASS | `F:\gs-lifecycle-server\evidence\comparison-keepInventory-true\269-2026-11-22_2125\` |
| Phase 2 | 2.3.260 | true (owner) | PASS | `F:\gs-lifecycle-server\evidence\comparison-keepInventory-true\260-2026-11-22_2134\` |

Owner checks recorded: first Respawn, no reconnect; block break, item use, combat, standing inventory pose.

## What this does **not** prove (explicit retraction)

- **Does not** identify the cause of the MAIN failure.
- **Does not** confirm that **2.3.269** fixes MAIN (2.3.260 also passed under the same disposable conditions).
- **Does not** make the minimal disposable stack **MAIN-equivalent**.
- **MAIN incident remains OPEN** until a **MAIN-matched** reproduction fails or passes with diagnostics.

## What this **does** show

- Mob death → respawn → stated checks can **PASS** on disposable with Graves + Polymer + GS 260 **or** 269 when `keepInventory=true`.
- The earlier hypothesis that GS respawn regression alone explains MAIN is **not supported** by this A/B (both versions pass).

## Next work

**MAIN-matched isolated reproduction** — see `docs/solutions/MAIN_PARITY_GAP_ANALYSIS.md` and `F:\gs-lifecycle-server\profiles\main-matched-repro\`.

No further identical owner mob-death tests on the minimal flat server unless a documented gap is closed or a new diagnostic question applies.

**FallingTree/sidebar checkpoint:** unchanged; resume after MAIN-matched repro or owner-directed promotion.