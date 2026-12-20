# AC-CLIENT-JAVA — remaining checks (GraniteSkills 2.3.274 on Apex MAIN)

Jar: `BA4CC1E67D3337D8BE1C4ED70A8DEC30CC39F52CF71585C82303697360A465C1`. MAIN unchanged.

**Already accepted on 274 (do not repeat):** FallingTree vein XP/notify; Ore Harvester XP/notifications; death/respawn/interactions; sidebar Smart/Off lifecycle and toggles; missing-sidebar closure; Litematica/action-bar coexistence (scoped); production pack smoke (scoped).

**Mana reuse cooldown rule:** per-ability configured reuse (`base + perLevel×(level−1)`, min 0, **max 120s**). **Charged Shot** may reuse immediately when computed cooldown is 0. **Sharp Hook** uses its short configured cooldown (~2 ticks base in default yml). Do not expect a global “must fail immediate reuse” on every ability.

**Closure:** Owner records pass/skip per item below on MAIN 274. Then run `upd_acceptance_274.py`, `upd_acceptance_matrix.py 2.3.274`, `make_review_bundle.py 2.3.274 0.2.0-alpha.23`. That may close **AC-CLIENT-JAVA** and **AC-MATRIX-FINAL** only; it does not auto-PASS unrelated acceptance rows.

See the numbered checklist in the latest chat message (authoritative wording).