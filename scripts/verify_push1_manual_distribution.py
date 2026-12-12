#!/usr/bin/env python3
"""Verify the DrivenByMoss manual remains available outside the runtime JAR."""
from pathlib import Path
import sys

ROOT = Path(__file__).resolve().parents[1]
UPSTREAM_MANUAL = Path("vendor/DrivenByMoss/src/main/resources/Documentation/DrivenByMoss-Manual.pdf")
DISTRIBUTION_MANUAL = Path("DrivenByMoss-Manual.pdf")
RUNTIME_MANUAL = Path("src/main/resources/DrivenByMoss-Manual.pdf")


def validate_manual(root: Path = ROOT) -> list[str]:
    """Require the exact upstream PDF in the distribution location, not runtime resources."""
    source = root / UPSTREAM_MANUAL
    distribution = root / DISTRIBUTION_MANUAL
    runtime = root / RUNTIME_MANUAL
    errors: list[str] = []
    if not source.is_file():
        errors.append(f"Upstream manual is missing: {UPSTREAM_MANUAL}")
    if not distribution.is_file():
        errors.append(f"Distribution manual is missing: {DISTRIBUTION_MANUAL}")
    if runtime.exists():
        errors.append(f"Manual must not be embedded in runtime resources: {RUNTIME_MANUAL}")
    if source.is_file() and distribution.is_file():
        source_bytes = source.read_bytes()
        distribution_bytes = distribution.read_bytes()
        if not source_bytes.startswith(b"%PDF-"):
            errors.append("Upstream manual is not a valid PDF.")
        if distribution_bytes != source_bytes:
            errors.append("Distribution manual differs from the pinned upstream PDF.")
    return errors


def main() -> int:
    errors = validate_manual()
    if errors:
        for error in errors:
            print("MANUAL DISTRIBUTION ERROR: " + error, file=sys.stderr)
        return 1
    print("Manual distribution passed: exact upstream PDF is retained outside the runtime JAR.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
