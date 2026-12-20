# -*- coding: utf-8 -*-
"""2.3.255 production manual + open Litematica coexistence."""
import json
from collections import Counter
from datetime import datetime, timezone
from pathlib import Path

ROOT = Path(r"F:\FabricAuraSkills\fabricauraskills")
ACCEPT = ROOT / ".cursor" / "granite-completion" / "acceptance-state.json"
VERSION = "2.3.255"
MATRIX_HISTORICAL = "2.3.254"
MATRIX_HASH = "C73CA97AF3FBD4B6540C51EA4AC40F3C3DAEE978AEBBBF6937343A2C8CB703C3"
PRODUCTION = "2.3.255"
PRODUCTION_HASH = "EC386D1BDB1708D6124B7329E9F96196576A227A2FFF17782F6E5F9EC81A0530"
TARGETED = (
    Path(rf"F:\gs-lifecycle-server\evidence\GraniteSkills-{VERSION}\targeted-verification\targeted-summary.csv")
)
DEFERRED = {"AC-CLIENT-BEDROCK", "AC-LIFECYCLE-GEYSER"}
PRODUCTION_PASSES = (
    f"Owner MAIN manual 2026-11-21 on GraniteSkills-{PRODUCTION} "
    f"(confirm sha256={PRODUCTION_HASH} on server): "
    "grindstone row+d disenchant, toggles, sleeping-mod — PASS; "
    "prior scoped passes retained (Sorcery, vein, cooldown, etc.). "
    "Grindstone blocker CLOSED (owner + grindstone-migration-probe). "
    "Litematica FAIL on current install — owner coexistence choice pending "
    "(docs/solutions/litematica-message-path-2026-11-21.md)."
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

    java = cases.get("AC-CLIENT-JAVA")
    if java:
        java["status"] = "BLOCKED"
        java["blockers"] = [
            "Litematica coexistence: owner must approve option 1/2/3 (action-bar-mod-coexistence.md).",
            "Confirm production jar sha256 on MAIN matches documented 2.3.255 build.",
        ]
        java["next_action"] = (
            "Owner: confirm mods hash; choose Litematica coexistence option; validate on live pack."
        )
        java.setdefault("evidence", []).append({
            "kind": "playtest",
            "ref": "docs/solutions/manual-playtest-incorporation-2026-11-21.md",
            "validated": True,
            "note": PRODUCTION_PASSES,
        })

    overlay = cases.get("AC-CLIENT-EXTERNAL-OVERLAY")
    if overlay:
        overlay["status"] = "BLOCKED"
        overlay["blockers"] = [
            "Litematica FAIL on current production (2.3.255 inferred); client-local path — hold/quiet ineffective.",
            "Owner choice required: retain limitation, server boss-bar alt, or client companion (not implemented).",
        ]
        overlay.setdefault("evidence", []).append({
            "kind": "playtest",
            "ref": "docs/solutions/litematica-message-path-2026-11-21.md",
            "validated": True,
            "note": "Sleeping-mod PASS (server). Litematica FAIL — MaLiLib client render vs Granite idle action_bar.idle.",
        })

    pack = cases.get("AC-PACK-PRODUCTION")
    if pack:
        pack["status"] = "BLOCKED"
        pack["blockers"] = [
            "Pending Litematica owner decision + validation on live pack.",
        ]

    matrix = cases.get("AC-MATRIX-FINAL")
    if matrix:
        matrix["status"] = "NOT STARTED"
        matrix["next_action"] = (
            f"Full matrix on 2.3.254 remains historical evidence; 2.3.255 uses targeted probes "
            "until product blockers clear. AC-CLIENT-JAVA partial, overlay, pack open."
        )

    data["cases"] = list(cases.values())
    data["version"] = VERSION
    data["overall"] = "INCOMPLETE"
    data["production_live_pair"] = f"GraniteSkills-{PRODUCTION}+GraniteLib-0.2.0-alpha.23"
    data["production_live_sha256"] = PRODUCTION_HASH
    data["candidate_pair"] = data["production_live_pair"]
    data["candidate_sha256"] = PRODUCTION_HASH
    data["grindstone_blocker"] = "CLOSED"
    data["grindstone_migration_probe"] = {
        "summary": rf"F:\gs-lifecycle-server\evidence\GraniteSkills-{VERSION}\grindstone-migration-probe\runtime.txt",
        "note": "Legacy grindstone_levels fixture; reload+restart; 36 XP once on EC386…255",
    }
    data["targeted_verification"] = {
        "summary": str(TARGETED),
        "note": "6 scoped probes + grindstone migration PASS; 2.3.254 matrix historical",
    }
    data["matrix_historical"] = {
        "version": MATRIX_HISTORICAL,
        "summary": rf"F:\gs-lifecycle-server\evidence\GraniteSkills-{MATRIX_HISTORICAL}\matrix-summary-final.csv",
        "note": "265/265 disposable — authoritative for 2.3.254 jar; 2.3.255 targeted run only",
    }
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