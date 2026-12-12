#!/usr/bin/env python3
"""Verify that Push 1 source assembly is deterministic on the local bench."""
from hashlib import sha256
from pathlib import Path
import subprocess
import sys

ROOT = Path(__file__).resolve().parents[1]
SNAPSHOT_PATHS = (
    Path("src/main/java"),
    Path("src/main/resources"),
    Path("src/assembly"),
    Path("maven-local-repository"),
    Path("pom.xml"),
    Path("DrivenByMoss-Manual.pdf"),
)


def snapshot_tree(root: Path = ROOT) -> tuple[tuple[str, str], ...]:
    """Return sorted relative paths and SHA-256 digests for CI's assembly inputs."""
    files = []
    for relative in SNAPSHOT_PATHS:
        path = root / relative
        if path.is_file():
            files.append(path)
        elif path.is_dir():
            files.extend(item for item in path.rglob("*") if item.is_file())

    return tuple(
        (
            path.relative_to(root).as_posix(),
            sha256(path.read_bytes()).hexdigest(),
        )
        for path in sorted(files, key=lambda item: item.relative_to(root).as_posix())
    )


def main() -> int:
    before = snapshot_tree()
    subprocess.run(
        [sys.executable, "scripts/prepare_push1.py"],
        cwd=ROOT,
        check=True,
    )
    after = snapshot_tree()
    if before != after:
        before_map = dict(before)
        after_map = dict(after)
        changed = sorted(
            path for path in before_map.keys() | after_map.keys()
            if before_map.get(path) != after_map.get(path)
        )
        print(
            "Push 1 source assembly is not reproducible. Changed paths:\n"
            + "\n".join(changed),
            file=sys.stderr,
        )
        return 1

    print(f"Push 1 source assembly is reproducible ({len(after)} files).")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
