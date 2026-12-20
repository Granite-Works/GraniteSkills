# -*- coding: utf-8 -*-
"""2.3.254 acceptance — 2.3.253 frozen for live testing; mana cap in this candidate."""
import json
from collections import Counter
from datetime import datetime, timezone
from pathlib import Path

ROOT = Path(r"F:\FabricAuraSkills\fabricauraskills")
ACCEPT = ROOT / ".cursor" / "granite-completion" / "acceptance-state.json"
VERSION = "2.3.254"
FROZEN_PAIR = "2.3.253"
DEFERRED = {"AC-CLIENT-BEDROCK", "AC-LIFECYCLE-GEYSER"}
JAVA_PARTIAL_SCOPE = (
    "Manual Java 2026-11-21 on GraniteSkills 2.3.250 (partial): both toggle commands; Smart HP/mana fade during "
    "regen; mode persistence; HP/mana persistence; death/respawn; selected abilities; menu safety; permissions; "
    "vein mining XP for tested ores/sizes. Not full ability matrix. "
    f"GraniteSkills {FROZEN_PAIR} frozen for live testing; {VERSION} adds mana CD cap after scaling."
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
        java["status"] = "BLOCKED"
        java["blockers"] = [
            f"GraniteSkills {FROZEN_PAIR} frozen for live playtest; {VERSION} retest pending: "
            "Sorcery menu, mana CD cap/levels, vein boss-bar aggregate, tooltips.",
        ]
        java["next_action"] = (
            "Run Java/production checklist on "
            f"GraniteSkills-{VERSION} after matrix; preserve scoped 2.3.250 passes only."
        )
        java.setdefault("evidence", []).append({
            "kind": "playtest",
            "ref": JAVA_PARTIAL_SCOPE,
            "validated": True,
            "note": "Historical partial on 2.3.250 only; do not promote newer builds without retest.",
        })

    overlay = cases.get("AC-CLIENT-EXTERNAL-OVERLAY")
    if overlay:
        overlay["status"] = "BLOCKED"

    pack = cases.get("AC-PACK-PRODUCTION")
    if pack:
        pack["status"] = "BLOCKED"

    matrix = cases.get("AC-MATRIX-FINAL")
    if matrix:
        matrix["status"] = "NOT STARTED"
        matrix["next_action"] = (
            f"Disposable matrix must complete on GraniteSkills-{VERSION}; product acceptance still "
            "waits on AC-CLIENT-JAVA, AC-CLIENT-EXTERNAL-OVERLAY, AC-PACK-PRODUCTION."
        )

    data["cases"] = list(cases.values())
    data["version"] = VERSION
    data["overall"] = "INCOMPLETE"
    data["frozen_live_pair"] = f"GraniteSkills-{FROZEN_PAIR}+GraniteLib-0.2.0-alpha.23"
    data["updated_at"] = datetime.now(timezone.utc).isoformat()
    data["unfinished_ids"] = [
        c["id"] for c in data["cases"]
        if c["status"] not in ("PASS", "EXCLUDED BY EXISTING SCOPE")
    ]
    data["summary"] = dict(Counter(c["status"] for c in data["cases"]))
    ACCEPT.write_text(json.dumps(data, indent=2) + "\n", encoding="utf-8")
    print("summary", data["summary"])
    print("unfinished", data["unfinished_ids"])


if __name__ == "__main__":
    main()