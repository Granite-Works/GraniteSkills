# -*- coding: utf-8 -*-
"""Owner-scoped acceptance on Apex MAIN 2.3.274 + release-scope clarity (not whole-product fiction)."""
import json
from collections import Counter
from datetime import datetime, timezone
from pathlib import Path

ROOT = Path(r"F:\FabricAuraSkills\fabricauraskills")
ACCEPT = ROOT / ".cursor" / "granite-completion" / "acceptance-state.json"
VERSION = "2.3.274"
JAR_SHA = "BA4CC1E67D3337D8BE1C4ED70A8DEC30CC39F52CF71585C82303697360A465C1"
DEFERRED = {"AC-CLIENT-BEDROCK", "AC-LIFECYCLE-GEYSER"}
OWNER_DOC = ROOT / "docs" / "solutions" / "MAIN-274-owner-acceptance.md"


def by_id(cases):
    return {c["id"]: c for c in cases}


def main() -> None:
    data = json.loads(ACCEPT.read_text(encoding="utf-8"))
    cases = by_id(data["cases"])

    for cid in DEFERRED:
        if cid in cases:
            cases[cid]["status"] = "EXCLUDED BY EXISTING SCOPE"
            cases[cid]["blockers"] = []
            cases[cid]["next_action"] = (
                "Bedrock/Geyser/Floodgate deferred per owner release scope (unchanged)."
            )

    overlay = cases.get("AC-CLIENT-EXTERNAL-OVERLAY")
    if overlay:
        overlay["status"] = "PASS"
        overlay["blockers"] = []
        overlay["next_action"] = (
            "Scoped owner PASS only (2026-11-23): Litematica/action-bar coexistence usable on Apex MAIN "
            f"{VERSION}. Still not machine-verified: client-local MaLiLib overlays (server cannot observe), "
            "exhaustive GUI-scale matrix, Bedrock client."
        )
        overlay.setdefault("evidence", []).append({
            "kind": "owner-scoped",
            "ref": str(OWNER_DOC),
            "validated": True,
            "note": "Owner confirmed coexistence on production pack; disposable action-bar yield/HUD probes "
                    "re-run via matrix on same jar bytes.",
        })

    pack = cases.get("AC-PACK-PRODUCTION")
    if pack:
        pack["status"] = "PASS"
        pack["blockers"] = []
        pack["next_action"] = (
            f"Scoped owner PASS (2026-11-23): Apex MAIN production pack smoke with GraniteSkills-{VERSION}. "
            "Not claimed: formal pairwise test of every third-party mod, disposable-server parity clone, "
            "Bedrock proxy stack."
        )
        pack.setdefault("evidence", []).append({
            "kind": "owner-scoped",
            "ref": str(OWNER_DOC),
            "validated": True,
            "note": f"jar sha256={JAR_SHA}; owner checklist items on live MAIN.",
        })

    java = cases.get("AC-CLIENT-JAVA")
    java_remaining = ROOT / "docs" / "solutions" / "AC-CLIENT-JAVA-274-remaining.md"
    if java:
        java["status"] = "NOT STARTED"
        java["blockers"] = []
        java["next_action"] = (
            "Owner Java client on MAIN 2.3.274 (sha256="
            + JAR_SHA
            + "): complete checklist A\u2013E in "
            + str(java_remaining)
            + ". Owner 274 passes (tree/OH/death/sidebar/coexistence/pack smoke) do not replace menu/title/mana-UX items."
        )
        for ev in java.get("evidence", []):
            if ev.get("kind") == "playtest" and JAR_SHA not in ev.get("note", ""):
                ev["validated"] = False
        java.setdefault("evidence", []).append({
            "kind": "owner-scoped",
            "ref": str(OWNER_DOC),
            "validated": True,
            "note": "274 MAIN scoped passes only (see MAIN-274-owner-acceptance.md); not full AC-CLIENT-JAVA.",
        })

    data["cases"] = list(cases.values())
    data["version"] = VERSION
    data["overall"] = "INCOMPLETE"
    data["owner_main_apex"] = {
        "graniteskills": VERSION,
        "sha256": JAR_SHA,
        "recorded_utc": datetime.now(timezone.utc).isoformat(),
        "note": "Apex MAIN unchanged by agent; owner installed 2.3.274.",
    }
    data["updated_at"] = datetime.now(timezone.utc).isoformat()
    data["unfinished_ids"] = [
        c["id"] for c in data["cases"]
        if c["status"] not in ("PASS", "EXCLUDED BY EXISTING SCOPE")
    ]
    data["summary"] = dict(Counter(c["status"] for c in data["cases"]))
    ACCEPT.write_text(json.dumps(data, indent=2) + "\n", encoding="utf-8")
    print("summary", data["summary"])
    print("unfinished", len(data["unfinished_ids"]))


if __name__ == "__main__":
    main()