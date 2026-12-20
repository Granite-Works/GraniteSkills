# -*- coding: utf-8 -*-
"""Apply 2.3.252 acceptance scope: defer Bedrock/Geyser; keep Java partial on 2.3.250; matrix vs product separate."""
import json
from collections import Counter
from datetime import datetime, timezone
from pathlib import Path

ROOT = Path(r"F:\FabricAuraSkills\fabricauraskills")
ACCEPT = ROOT / ".cursor" / "granite-completion" / "acceptance-state.json"
SERVER = Path(r"F:\gs-lifecycle-server")
VERSION = "2.3.252"
DEFERRED = {"AC-CLIENT-BEDROCK", "AC-LIFECYCLE-GEYSER"}
JAVA_PARTIAL_SCOPE = (
    "Manual Java 2026-11-21 on GraniteSkills 2.3.250 (partial): both toggle commands; Smart HP/mana fade during "
    "regen; mode persistence; HP/mana persistence; death/respawn; selected abilities; menu safety; permissions; "
    "vein mining XP for tested ores/sizes. Not full ability matrix. 2.3.252 fixes require dedicated retest."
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
            "2.3.252 retest pending: Sorcery menu, mana 120s CD, vein boss-bar aggregate, ability tooltip wrap.",
        ]
        java["next_action"] = (
            "Production/Java retest on GraniteSkills-" + VERSION + ": checklist in "
            "docs/solutions/sorcery-sorcerer-messages-and-2.3.252-fixes.md. "
            "Prior partial playtest remains scoped to 2.3.250 only."
        )
        java.setdefault("evidence", []).append({
            "kind": "playtest",
            "ref": JAVA_PARTIAL_SCOPE,
            "validated": True,
            "note": "Historical partial scope preserved; do not promote 2.3.252 behavior without retest.",
        })

    overlay = cases.get("AC-CLIENT-EXTERNAL-OVERLAY")
    if overlay:
        overlay["status"] = "BLOCKED"
        overlay.setdefault("evidence", []).append({
            "kind": "regression",
            "ref": "docs/solutions/sorcery-sorcerer-messages-and-2.3.252-fixes.md",
            "validated": False,
            "note": "Vein notification aggregation does not replace overlay readability acceptance.",
        })

    pack = cases.get("AC-PACK-PRODUCTION")
    if pack:
        pack["status"] = "BLOCKED"
        pack["next_action"] = f"Run GraniteSkills-{VERSION} in production mod pack; confirm OH per-ore breaks + skill XP."

    matrix = cases.get("AC-MATRIX-FINAL")
    if matrix:
        matrix["status"] = "NOT STARTED"
        matrix["next_action"] = (
            f"Disposable-server matrix must complete on GraniteSkills-{VERSION} "
            f"({SERVER / f'evidence/GraniteSkills-{VERSION}' / 'matrix-summary.csv'}); "
            "then run tools/upd_acceptance_matrix.py. Whole-product acceptance "
            "still waits on AC-CLIENT-EXTERNAL-OVERLAY and AC-PACK-PRODUCTION."
        )
        matrix["depends_on"] = sorted(
            c["id"]
            for c in data["cases"]
            if c["status"] != "EXCLUDED BY EXISTING SCOPE" and c["id"] != "AC-MATRIX-FINAL"
        )
        for ev in list(matrix.get("evidence", [])):
            if ev.get("kind") == "dedicated-server" and "2.3.251" in str(ev.get("note", "")):
                ev["validated"] = False
                ev["note"] = f"Historical 2.3.251 matrix; supersede with {VERSION} matrix-summary.csv when complete."

    data["cases"] = list(cases.values())
    data["version"] = VERSION
    data["overall"] = "INCOMPLETE"
    data["updated_at"] = datetime.now(timezone.utc).isoformat()
    data["release_scope"] = {
        "deferred": sorted(DEFERRED),
        "note": "Bedrock/Geyser/Floodgate not in release acceptance scope.",
    }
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