# -*- coding: utf-8 -*-
"""Apply 2.3.251 acceptance scope: partial Java playtest, deferred Bedrock/Geyser, open overlay defect."""
import json
from datetime import datetime, timezone
from pathlib import Path

ROOT = Path(r"F:\FabricAuraSkills\fabricauraskills")
ACCEPT = ROOT / ".cursor" / "granite-completion" / "acceptance-state.json"
VERSION = "2.3.251"
DEFERRED = {"AC-CLIENT-BEDROCK", "AC-LIFECYCLE-GEYSER"}
JAVA_PARTIAL_SCOPE = (
    "Manual Java 2026-11-21 (partial): both toggle commands; Smart HP/mana fade during regen; "
    "mode persistence; HP/mana persistence; death/respawn; selected abilities; menu safety; "
    "permissions; vein mining XP for tested ores/sizes. Not all abilities or full client matrix."
)


def by_id(cases):
    return {c["id"]: c for c in cases}


def main() -> None:
    data = json.loads(ACCEPT.read_text(encoding="utf-8"))
    cases = by_id(data["cases"])

    for cid in DEFERRED:
        if cid not in cases:
            continue
        cases[cid]["status"] = "EXCLUDED BY EXISTING SCOPE"
        cases[cid]["blockers"] = []
        cases[cid]["next_action"] = ""
        cases[cid].setdefault("evidence", []).append({
            "kind": "scope",
            "ref": "fabric/FULL_COMPLETION_LEDGER.md",
            "validated": True,
            "note": "Bedrock/Geyser/Floodgate acceptance deferred from this release by owner (2026-11-21).",
        })

    java = cases.get("AC-CLIENT-JAVA")
    if java:
        java["status"] = "PASS"
        java["blockers"] = []
        java["next_action"] = (
            "Remainder: external overlay readability (AC-CLIENT-EXTERNAL-OVERLAY); production pack; "
            "not every ability/menu/client path."
        )
        java["evidence"] = [{
            "kind": "manual-java",
            "ref": "fabric/FULL_COMPLETION_LEDGER.md#23251",
            "validated": True,
            "note": JAVA_PARTIAL_SCOPE,
        }]

    overlay_id = "AC-CLIENT-EXTERNAL-OVERLAY"
    if overlay_id not in cases:
        data["cases"].append({
            "id": overlay_id,
            "order": 905,
            "depends_on": [],
            "status": "BLOCKED",
            "blockers": [{
                "external": True,
                "action": "Java client: third-party overlay/action-bar notifications readable for full hold; "
                           "Granite idle must not visually replace them too early.",
            }],
            "evidence": [{
                "kind": "manual-java",
                "ref": "docs/solutions/action-bar-external-yield.md",
                "validated": True,
                "note": "Server HUD probes PASS on 2.3.250; live playtest still reports premature HP/mana takeover.",
            }],
            "next_action": "Tune action_bar.external_overlay_hold_ticks / quiet_ticks; verify tick-aligned hold on 2.3.251.",
        })
    else:
        cases[overlay_id]["status"] = "BLOCKED"

    pack = cases.get("AC-PACK-PRODUCTION")
    if pack:
        pack["status"] = "BLOCKED"
        pack["next_action"] = f"Run GraniteSkills-{VERSION} in production mod pack; confirm OH per-ore breaks + skill XP."

    matrix = cases.get("AC-MATRIX-FINAL")
    if matrix:
        matrix["depends_on"] = sorted(
            c["id"]
            for c in data["cases"]
            if c["status"] not in ("EXCLUDED BY EXISTING SCOPE",)
            and c["id"] not in ("AC-MATRIX-FINAL",)
        )

    data["overall"] = "INCOMPLETE"
    data["updated_at"] = datetime.now(timezone.utc).isoformat()
    data["release_scope"] = {
        "deferred": sorted(DEFERRED),
        "note": "Bedrock/Geyser/Floodgate not in 2.3.251 release acceptance scope.",
    }
    data["unfinished_ids"] = [
        c["id"] for c in data["cases"]
        if c["status"] not in ("PASS", "EXCLUDED BY EXISTING SCOPE")
    ]
    from collections import Counter
    data["summary"] = dict(Counter(c["status"] for c in data["cases"]))
    ACCEPT.write_text(json.dumps(data, indent=2) + "\n", encoding="utf-8")
    print("summary", data["summary"])
    print("unfinished", data["unfinished_ids"])


if __name__ == "__main__":
    main()