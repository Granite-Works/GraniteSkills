# -*- coding: utf-8 -*-
"""Assemble the review ZIP for one frozen GraniteSkills + GraniteLib pair.

Usage: python tools/make_review_bundle.py <graniteskills version> <granitelib version>
Writes F:/FabricAuraSkills/fabric/review-bundle-<version>/ and GraniteSkills_Review_<version>.zip.
"""
import hashlib
import shutil
import subprocess
import sys
import zipfile
from pathlib import Path

from granitelib_paths import granitelib_build_dir, granitelib_jar

ROOT = Path(__file__).resolve().parent.parent
SERVER = Path(r"F:\gs-lifecycle-server")
OUT_PARENT = ROOT.parent / "fabric"
MODULES = ("api", "common", "fabric")
SERVER_SCRIPTS = ("scripts/compile-probe.ps1", "scripts/run-probe.ps1", "scripts/run-matrix.ps1",
                  "scripts/run-lifecycle.ps1", "scripts/mysql-fail-hash.ps1", "scripts/check-review-v2.py",
                  "run_lifecycle.py")
REPO_TOOLS = ("tools/upd_acceptance_matrix.py", "tools/make_source_archive.py", "tools/make_review_bundle.py")


def sha(path: Path) -> str:
    h = hashlib.sha256()
    with path.open("rb") as f:
        for chunk in iter(lambda: f.read(1 << 20), b""):
            h.update(chunk)
    return h.hexdigest().upper()


def copytree(src: Path, dst: Path) -> None:
    shutil.copytree(src, dst, ignore=shutil.ignore_patterns("classes"), dirs_exist_ok=True)


def main() -> None:
    version, lib_version = sys.argv[1], sys.argv[2]
    bundle = OUT_PARENT / f"review-bundle-{version}"
    if bundle.exists():
        shutil.rmtree(bundle)
    bundle.mkdir(parents=True)

    jars = bundle / "jars"
    jars.mkdir()
    for name in (f"GraniteSkills-{version}.jar", f"GraniteSkills-{version}-sources.jar"):
        shutil.copy2(ROOT / "fabric" / "build" / "libs" / name, jars)
    shutil.copy2(granitelib_jar(ROOT, lib_version), jars)
    shutil.copy2(granitelib_jar(ROOT, lib_version, sources=True), jars)

    subprocess.run([sys.executable, str(ROOT / "tools" / "make_source_archive.py"), str(bundle / "provenance"),
                    version], check=True)

    for module in MODULES:
        build = ROOT / module / "build"
        tr = build / "test-results" / "test"
        rep = build / "reports" / "tests" / "test"
        if tr.is_dir():
            copytree(tr, bundle / "test-reports" / module / "test-results")
        if rep.is_dir():
            copytree(rep, bundle / "test-reports" / module / "html")
    lib_build = granitelib_build_dir(ROOT)
    lib_tr = lib_build / "test-results" / "test"
    lib_rep = lib_build / "reports" / "tests" / "test"
    if lib_tr.is_dir():
        copytree(lib_tr, bundle / "test-reports" / "granitelib-fabric" / "test-results")
    if lib_rep.is_dir():
        copytree(lib_rep, bundle / "test-reports" / "granitelib-fabric" / "html")

    evidence = SERVER / "evidence"
    copytree(evidence / f"GraniteSkills-{version}", bundle / "evidence" / f"GraniteSkills-{version}")
    for extra in evidence.glob("matrix-*-attempt*.csv"):
        shutil.copy2(extra, bundle / "evidence" / extra.name)
    for console in SERVER.glob(f"matrix-{version.rsplit('.', 1)[-1]}*-console.txt"):
        shutil.copy2(console, bundle / "evidence" / console.name)

    probes = bundle / "probes"
    for src in sorted(SERVER.glob("*-probe-src")) + [SERVER / "probe-src", SERVER / "matrix-harness-src"]:
        copytree(src, probes / src.name)

    scripts = bundle / "scripts"
    for rel in SERVER_SCRIPTS:
        (scripts / "server" / rel).parent.mkdir(parents=True, exist_ok=True)
        shutil.copy2(SERVER / rel, scripts / "server" / rel)
    for rel in REPO_TOOLS:
        (scripts / "repo" / rel).parent.mkdir(parents=True, exist_ok=True)
        shutil.copy2(ROOT / rel, scripts / "repo" / rel)

    state = bundle / "state"
    state.mkdir()
    shutil.copy2(ROOT / ".cursor" / "granite-completion" / "acceptance-state.json", state)
    shutil.copy2(ROOT / "fabric" / "FULL_COMPLETION_LEDGER.md", state)
    shutil.copytree(ROOT / "docs" / "solutions", bundle / "docs" / "solutions")

    (bundle / "EVIDENCE_LABELS.md").write_text(f"""# Evidence labels

| Artifact | Scope |
|----------|-------|
| `evidence/GraniteSkills-{version}/matrix-summary.csv` | **Current pair ({version})**: full disposable-server matrix re-run; every probe row in this CSV was executed against the jars named in each probe folder's `runtime.txt` (GraniteSkills + GraniteLib SHA-256). |
| `evidence/GraniteSkills-2.3.247/` | **Historical only** — earlier matrix archive; not the authority for {version} rows. |
| `evidence/matrix-247-rerun-console.txt` | **Historical (2.3.247)** console log only. |
| `evidence/GraniteSkills-{version}/mysql-*` | **Current pair** MySQL 8.4.13 on `127.0.0.1:3307` (disposable `deps/mysql84-data`). Suite seeds restart; run `mysql-suite` before `mysql-restart`. |
| `evidence/GraniteSkills-{version}/lib-consumer/` | **Current pair** `IndependentMenuConsumerTest` against packaged `granitelib-fabric-{lib_version}.jar`. |

**Pending manual:** AC-CLIENT-EXTERNAL-OVERLAY (live overlay readability), AC-PACK-PRODUCTION. Bedrock/Geyser/Floodgate deferred from this release scope — see REPRODUCE.md.
""", encoding="utf-8")

    (bundle / "REPRODUCE.md").write_text(f"""# Reproduce GraniteSkills {version} + GraniteLib {lib_version}

## Build from the bundled source
1. Unzip `provenance/GraniteSkills-{version}-buildable-source.zip` (or check out the commit in
   `provenance/BASE_COMMIT.txt` and apply `tracked-changes.patch` plus the files in `untracked-files.txt`).
2. Java 25: build GraniteLib from https://github.com/Granite-Works/Granite-Library
   (`gradlew build`), then `gradlew -PfabricOnly=true :fabric:build -x test --no-daemon`
   with `-PgranitelibJar` pointing at `granitelib-fabric-{lib_version}.jar`.
3. Compare `fabric/build/libs/GraniteSkills-{version}*.jar` and the GraniteLib jar
   with `HASHES.txt` (`jars/`).

## Unit tests
`gradlew :api:test :common:test :fabric:test` (reports in `test-reports/`).
GraniteLib unit tests and `granitelib-consumer` run in the Granite-Library repository.

## Disposable-server probes
Server: Fabric 26.3, loader 0.20.1, Fabric API 0.166.2+26.3, at `F:\\gs-lifecycle-server`; mods = the two jars in
`jars/` plus Fabric API (and LuckPerms). MySQL probes need MySQL 8.4 on 127.0.0.1:3307 (gs/gs, db graniteskills).
- Copy `probes/*` into the server root and `scripts/server/*` into it (keeping `scripts/`).
- Full matrix: `scripts\\run-matrix.ps1` (resets config from `_config-baseline` per probe, writes
  `evidence\\GraniteSkills-{version}\\matrix-summary.csv` and one folder per probe with `runtime.txt` jar hashes).
- One probe: `scripts\\run-matrix.ps1 -Only <name>-probe-src`.
- Two-boot lifecycle: `scripts\\run-lifecycle.ps1`.
- Acceptance update: `python tools/upd_acceptance_matrix.py {version}`.

## Not covered here (manual testing)
AC-CLIENT-EXTERNAL-OVERLAY, AC-PACK-PRODUCTION (Bedrock/Geyser/Floodgate deferred).
""", encoding="utf-8")

    lines = [f"{sha(p)}  {p.relative_to(bundle).as_posix()}" for p in sorted(bundle.rglob("*")) if p.is_file()]
    (bundle / "HASHES.txt").write_text("\n".join(lines) + "\n", encoding="utf-8")

    archive = OUT_PARENT / f"GraniteSkills_Review_{version}.zip"
    with zipfile.ZipFile(archive, "w", zipfile.ZIP_DEFLATED, strict_timestamps=False) as z:
        for p in sorted(bundle.rglob("*")):
            if p.is_file():
                z.write(p, Path(bundle.name) / p.relative_to(bundle))
    print(f"{archive} sha256={sha(archive)} files={len(lines) + 1}")


if __name__ == "__main__":
    main()
