# -*- coding: utf-8 -*-
"""2.3.256 sidebar candidate disposable verification; production unchanged on 2.3.255."""
import json
from collections import Counter
from datetime import datetime, timezone
from pathlib import Path

ROOT = Path(r"F:\FabricAuraSkills\fabricauraskills")
ACCEPT = ROOT / ".cursor" / "granite-completion" / "acceptance-state.json"
CANDIDATE = "2.3.256"
PRODUCTION = "2.3.255"
PRODUCTION_HASH = "EC386D1BDB1708D6124B7329E9F96196576A227A2FFF17782F6E5F9EC81A0530"
CANDIDATE_HASH = "92DCD64A4B31EA64E705CDB93A2C35B9FDCCF37D8BEA31AA4F96ECCAF0ADF013"
LIB_HASH = "8B70AF3D41CF0545DAC64EB7AF9A3410DA31F6C4BB8F5421FE9631C935A52A71"
TARGETED = Path(
    rf"F:\gs-lifecycle-server\evidence\GraniteSkills-{CANDIDATE}\targeted-verification\targeted-summary.csv"
)
DEFERRED = {"AC-CLIENT-BEDROCK", "AC-LIFECYCLE-GEYSER"}


def by_id(cases):
    return {c["id"]: c for c in cases}


def main() -> None:
    data = json.loads(ACCEPT.read_text(encoding="utf-8"))
    cases = by_id(data["cases"])

    for cid in DEFERRED:
        if cid in cases:
            cases[cid]["status"] = "EXCLUDED BY EXISTING SCOPE"
            cases[cid]["blockers"] = []
            cases[cid]["next_action"] = ""

    overlay = cases.get("AC-CLIENT-EXTERNAL-OVERLAY")
    if overlay:
        overlay["status"] = "BLOCKED"
        overlay["blockers"] = [
            "Visual acceptance pending: sidebar at GUI scales + Litematica readability (owner).",
            "Disposable sidebar layout 10/10 PASS on 2.3.256; production still 2.3.255.",
        ]
        overlay.setdefault("evidence", []).append({
            "kind": "disposable",
            "ref": str(TARGETED),
            "validated": True,
            "note": "Sidebar + packet path probes PASS; idle HP/mana graniteIdleAb=0.",
        })

    java = cases.get("AC-CLIENT-JAVA")
    if java:
        java["status"] = "BLOCKED"
        java["blockers"] = [
            "Install candidate on MAIN only after owner manual visual checklist.",
            f"Production remains GraniteSkills-{PRODUCTION} sha256={PRODUCTION_HASH}.",
        ]

    pack = cases.get("AC-PACK-PRODUCTION")
    if pack:
        pack["status"] = "BLOCKED"
        pack["blockers"] = [
            "Litematica retest with sidebar Always on 2.3.256 before close.",
        ]

    data["cases"] = list(cases.values())
    data["version"] = CANDIDATE
    data["overall"] = "INCOMPLETE"
    data["production_live_pair"] = f"GraniteSkills-{PRODUCTION}+GraniteLib-0.2.0-alpha.23"
    data["production_live_sha256"] = PRODUCTION_HASH
    data["candidate_pair"] = f"GraniteSkills-{CANDIDATE}+GraniteLib-0.2.0-alpha.23"
    data["candidate_sha256"] = CANDIDATE_HASH
    data["candidate_granitelib_sha256"] = LIB_HASH
    data["grindstone_blocker"] = "CLOSED"
    data["targeted_verification_256"] = {
        "summary": str(TARGETED),
        "runtime": rf"F:\gs-lifecycle-server\evidence\GraniteSkills-{CANDIDATE}\targeted-verification\runtime.txt",
        "note": "9 targeted probes + grindstone migration + sidebar-layout/persist; visual pending",
    }
    data["updated_at"] = datetime.now(timezone.utc).isoformat()
    data["unfinished_ids"] = [
        c["id"] for c in data["cases"]
        if c["status"] not in ("PASS", "EXCLUDED BY EXISTING SCOPE")
    ]
    data["summary"] = dict(Counter(c["status"] for c in data["cases"]))
    ACCEPT.write_text(json.dumps(data, indent=2) + "\n", encoding="utf-8")
    print("candidate", CANDIDATE_HASH)
    print("summary", data["summary"])


if __name__ == "__main__":
    main()