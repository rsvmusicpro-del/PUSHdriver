#!/usr/bin/env python3
"""Reject runtime references to libraries removed from the Push 1 package."""
from __future__ import annotations

import re
from pathlib import Path
import sys

ROOT = Path(__file__).resolve().parents[1]
FORBIDDEN = (
    re.compile(r"\bde\.mossgrabers\.nativefilechooser(?:\.|\b)", re.IGNORECASE),
    re.compile(r"\bNativeFileChooser\b"),
    re.compile(r"\bcom\.sun\.jna(?:\.|\b)"),
)


def find_forbidden_references(source_root: Path) -> list[str]:
    """Return file:line diagnostics for forbidden runtime symbols and packages."""
    failures: list[str] = []
    if not source_root.is_dir():
        return [f"Runtime source directory is missing: {source_root}"]
    candidates = list(source_root.rglob("*.java"))
    services = source_root.parent / "resources" / "META-INF" / "services"
    if services.is_dir():
        candidates.extend(path for path in services.rglob("*") if path.is_file())
    for path in sorted(candidates):
        try:
            lines = path.read_text(encoding="utf-8").splitlines()
        except (OSError, UnicodeError) as error:
            failures.append(f"Cannot inspect runtime input {path}: {error}")
            continue
        try:
            display_path = path.relative_to(ROOT).as_posix()
        except ValueError:
            display_path = path.as_posix()
        for line_number, line in enumerate(lines, 1):
            if any(pattern.search(line) for pattern in FORBIDDEN):
                failures.append(f"{display_path}:{line_number}: removed dependency reference")
    return failures


def main() -> int:
    failures = find_forbidden_references(ROOT / "src/main/java")
    if failures:
        for failure in failures:
            print("RUNTIME DEPENDENCY ERROR: " + failure, file=sys.stderr)
        return 1
    print("Runtime dependency audit passed: no NativeFileChooser or JNA source references.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
