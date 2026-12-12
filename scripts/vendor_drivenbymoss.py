#!/usr/bin/env python3
"""Create and verify the reviewed, minimal DrivenByMoss 19.2.2 source snapshot."""
from __future__ import annotations

import argparse
import hashlib
import json
from pathlib import Path
import shutil
import subprocess
import sys

UPSTREAM_REPOSITORY = "https://github.com/git-moss/DrivenByMoss"
UPSTREAM_VERSION = "19.2.2"
UPSTREAM_COMMIT = "013620c1330cdcf896e96ef8fdc8a2123e4fce6a"
MANIFEST_NAME = "UPSTREAM-MANIFEST.json"
COMMIT_NAME = "UPSTREAM-COMMIT.txt"

# These are the exact upstream inputs consumed by scripts/prepare_push1.py.
COPY_DIRECTORIES = (
    "src/main/java/de/mossgrabers/framework",
    "src/main/java/de/mossgrabers/bitwig/framework",
    "src/main/java/de/mossgrabers/bitwig/controller/ableton/push",
    "src/main/java/de/mossgrabers/controller/ableton/push",
    "src/main/resources/devices",
    "src/main/resources/images",
    "maven-local-repository",
)
COPY_FILES = (
    "LICENSE",
    "pom.xml",
    "src/assembly/dep.xml",
    "src/main/resources/Documentation/DrivenByMoss-Manual.pdf",
)


def sha256(path: Path) -> str:
    digest = hashlib.sha256()
    with path.open("rb") as stream:
        for chunk in iter(lambda: stream.read(1024 * 1024), b""):
            digest.update(chunk)
    return digest.hexdigest()


def verify_vendor(vendor_root: Path) -> list[str]:
    """Fail closed if the vendored snapshot is incomplete or modified."""
    errors: list[str] = []
    commit_file = vendor_root / COMMIT_NAME
    manifest_file = vendor_root / MANIFEST_NAME
    if not commit_file.is_file():
        return [f"Vendored DrivenByMoss commit marker is missing: {commit_file}"]
    if commit_file.read_text(encoding="utf-8").strip() != UPSTREAM_COMMIT:
        errors.append(
            f"Vendored DrivenByMoss revision is not {UPSTREAM_COMMIT}."
        )
    if not manifest_file.is_file():
        return errors + [f"Vendored DrivenByMoss manifest is missing: {manifest_file}"]
    try:
        manifest = json.loads(manifest_file.read_text(encoding="utf-8"))
    except (OSError, json.JSONDecodeError) as error:
        return errors + [f"Cannot read vendored DrivenByMoss manifest: {error}"]
    if manifest.get("repository") != UPSTREAM_REPOSITORY:
        errors.append("Vendored DrivenByMoss manifest has an unexpected repository.")
    if manifest.get("version") != UPSTREAM_VERSION:
        errors.append("Vendored DrivenByMoss manifest has an unexpected version.")
    if manifest.get("commit") != UPSTREAM_COMMIT:
        errors.append("Vendored DrivenByMoss manifest has an unexpected commit.")
    if manifest.get("license") != "LGPL-3.0":
        errors.append("Vendored DrivenByMoss manifest has an unexpected license.")
    license_path = vendor_root / "LICENSE"
    if license_path.is_file():
        license_text = license_path.read_text(encoding="utf-8", errors="replace")
        if "GNU LESSER GENERAL PUBLIC LICENSE" not in license_text:
            errors.append("Vendored DrivenByMoss LICENSE is not the upstream LGPL-3.0 text.")
    else:
        errors.append("Vendored DrivenByMoss LGPL-3.0 license file is missing.")
    entries = manifest.get("files")
    if not isinstance(entries, list):
        return errors + ["Vendored DrivenByMoss manifest has no file inventory."]
    expected: dict[str, str] = {}
    for entry in entries:
        if not isinstance(entry, dict) or not isinstance(entry.get("path"), str) or not isinstance(entry.get("sha256"), str):
            errors.append("Vendored DrivenByMoss manifest contains an invalid entry.")
            continue
        relative = Path(entry["path"])
        if relative.is_absolute() or ".." in relative.parts:
            errors.append(f"Unsafe path in vendored DrivenByMoss manifest: {entry['path']}")
            continue
        if entry["path"] in expected:
            errors.append(f"Duplicate path in vendored DrivenByMoss manifest: {entry['path']}")
            continue
        expected[entry["path"]] = entry["sha256"]
    actual_paths = {
        path.relative_to(vendor_root).as_posix()
        for path in vendor_root.rglob("*")
        if path.is_file() and path.name not in {MANIFEST_NAME, COMMIT_NAME}
    } if vendor_root.is_dir() else set()
    if actual_paths != set(expected):
        errors.append(
            "Vendored DrivenByMoss file inventory differs from its manifest: "
            f"missing={sorted(set(expected) - actual_paths)}, "
            f"unexpected={sorted(actual_paths - set(expected))}"
        )
    for relative, expected_hash in expected.items():
        path = vendor_root / relative
        if path.is_file() and sha256(path) != expected_hash:
            errors.append(f"Vendored DrivenByMoss file hash mismatch: {relative}")
    return errors


def create_vendor(source: Path, destination: Path) -> None:
    try:
        actual_commit = subprocess.run(
            ["git", "-C", str(source), "rev-parse", "HEAD"],
            check=True, capture_output=True, text=True,
        ).stdout.strip()
    except (OSError, subprocess.CalledProcessError) as error:
        raise SystemExit(f"Cannot verify source DrivenByMoss checkout: {error}") from error
    if actual_commit != UPSTREAM_COMMIT:
        raise SystemExit(
            f"Refusing to vendor DrivenByMoss {actual_commit}; expected {UPSTREAM_COMMIT}."
        )
    if destination.exists():
        shutil.rmtree(destination)
    destination.mkdir(parents=True)
    for relative in COPY_DIRECTORIES:
        origin = source / relative
        if not origin.is_dir():
            raise SystemExit(f"Required upstream source directory is missing: {relative}")
        shutil.copytree(origin, destination / relative)
    for relative in COPY_FILES:
        origin = source / relative
        if not origin.is_file():
            raise SystemExit(f"Required upstream source file is missing: {relative}")
        target = destination / relative
        target.parent.mkdir(parents=True, exist_ok=True)
        shutil.copy2(origin, target)

    (destination / COMMIT_NAME).write_text(UPSTREAM_COMMIT + "\n", encoding="utf-8")
    (destination / "PROVENANCE.md").write_text(
        "# DrivenByMoss vendored source snapshot\n\n"
        f"- Repository: {UPSTREAM_REPOSITORY}\n"
        f"- Release: {UPSTREAM_VERSION}\n"
        f"- Commit: `{UPSTREAM_COMMIT}`\n"
        "- License: GNU Lesser General Public License v3.0 (LGPL-3.0).\n"
        "- Scope: only the source, resources, Maven metadata and local artifacts consumed by PUSHdriver's assembly pipeline.\n"
        "- Integrity: every included upstream file is listed with its SHA-256 digest in `UPSTREAM-MANIFEST.json`.\n"
        "- Local adaptations are maintained separately in PUSHdriver's `overrides/` and `scripts/` directories.\n",
        encoding="utf-8",
    )
    files = sorted(
        path for path in destination.rglob("*")
        if path.is_file() and path.name not in {MANIFEST_NAME, COMMIT_NAME}
    )
    manifest = {
        "repository": UPSTREAM_REPOSITORY,
        "version": UPSTREAM_VERSION,
        "commit": UPSTREAM_COMMIT,
        "license": "LGPL-3.0",
        "files": [
            {
                "path": path.relative_to(destination).as_posix(),
                "sha256": sha256(path),
            }
            for path in files
        ],
    }
    (destination / MANIFEST_NAME).write_text(
        json.dumps(manifest, indent=2, sort_keys=True) + "\n", encoding="utf-8"
    )
    errors = verify_vendor(destination)
    if errors:
        raise SystemExit("\n".join(errors))
    print(
        f"Vendored DrivenByMoss {UPSTREAM_VERSION} ({UPSTREAM_COMMIT}): "
        f"{len(files)} files verified."
    )


def main() -> int:
    root = Path(__file__).resolve().parents[1]
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--source", type=Path, default=root / "upstream")
    parser.add_argument("--destination", type=Path, default=root / "vendor/DrivenByMoss")
    parser.add_argument("--verify-only", action="store_true")
    args = parser.parse_args()
    if args.verify_only:
        errors = verify_vendor(args.destination)
        if errors:
            print("\n".join(errors), file=sys.stderr)
            return 1
        print("Vendored DrivenByMoss provenance and SHA-256 manifest verified.")
        return 0
    create_vendor(args.source.resolve(), args.destination.resolve())
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
