# -*- coding: utf-8 -*-
"""Locate the packaged GraniteLib jar from the separate Granite-Library repo."""
from __future__ import annotations

import os
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent


def granitelib_version(root: Path = ROOT) -> str:
    props = (root / "gradle.properties").read_text(encoding="utf-8")
    match = re.search(r"^granitelibVersion=(.+)$", props, re.M)
    if not match:
        raise SystemExit("gradle.properties must define granitelibVersion")
    return match.group(1).strip()


def granitelib_jar(root: Path = ROOT, version: str | None = None, sources: bool = False) -> Path:
    lib_version = version or granitelib_version(root)
    suffix = "-sources.jar" if sources else ".jar"
    named = f"granitelib-fabric-{lib_version}{suffix}"
    override = os.environ.get("GRANITELIB_JAR", "").strip()
    candidates: list[Path] = []
    if override:
        override_path = Path(override)
        if sources:
            candidates.append(override_path.with_name(override_path.stem + "-sources.jar"))
        else:
            candidates.append(override_path)
    candidates.extend(
        [
            root / "libs" / named,
            root / ".granitelib" / "granitelib-fabric" / "build" / "libs" / named,
            root.parent / "Granite-Library" / "granitelib-fabric" / "build" / "libs" / named,
        ]
    )
    for path in candidates:
        if path.is_file():
            return path
    checked = ", ".join(str(path) for path in candidates)
    raise FileNotFoundError(
        f"Missing GraniteLib jar {named}. Build https://github.com/Granite-Works/Granite-Library "
        f"or set GRANITELIB_JAR. Checked: {checked}"
    )


def granitelib_build_dir(root: Path = ROOT) -> Path:
    for candidate in (
        root / ".granitelib" / "granitelib-fabric" / "build",
        root.parent / "Granite-Library" / "granitelib-fabric" / "build",
    ):
        if candidate.is_dir():
            return candidate
    return root.parent / "Granite-Library" / "granitelib-fabric" / "build"
