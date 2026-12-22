#!/usr/bin/env python3
"""Build and run the complete Ableton Push 1 virtual test bench."""
from pathlib import Path
import argparse
import re
import shutil
import subprocess
import sys

ROOT = Path(__file__).resolve().parents[1]


def bounded_int(minimum: int, maximum: int):
    """Build an argparse converter that rejects unsupported fuzz ranges early."""
    def parse(value: str) -> int:
        try:
            parsed = int(value)
        except ValueError as error:
            raise argparse.ArgumentTypeError("must be an integer") from error
        if not minimum <= parsed <= maximum:
            raise argparse.ArgumentTypeError(
                f"must be between {minimum} and {maximum}"
            )
        return parsed

    return parse


def parse_fuzz_seed(value: str) -> int:
    """Parse the documented decimal/hex seed syntax within Java's signed-long range."""
    if not re.fullmatch(r"[+-]?(?:[0-9]+|0[xX][0-9a-fA-F]+)", value):
        raise argparse.ArgumentTypeError("must be a decimal or 0x-prefixed hexadecimal integer")
    try:
        parsed = int(value, 16 if "0x" in value.lower() else 10)
    except ValueError as error:
        raise argparse.ArgumentTypeError("must be a valid integer") from error
    if not -(1 << 63) <= parsed <= (1 << 63) - 1:
        raise argparse.ArgumentTypeError("must fit in a signed 64-bit integer")
    return parsed


def run(command: list[str]) -> None:
    print("\n$", " ".join(command), flush=True)
    subprocess.run(command, cwd=ROOT, check=True)


def main() -> int:
    parser = argparse.ArgumentParser(
        description="Assemble, build, verify and run the PUSHdriver virtual Push 1 bench."
    )
    parser.add_argument(
        "--gui",
        action="store_true",
        help="Open the Swing virtual Push 1 after the automated tests pass.",
    )
    parser.add_argument(
        "--fuzz-actions",
        type=bounded_int(64, 100000),
        help="Number of generated actions per view/seed scenario (64..100000; default: 256).",
    )
    parser.add_argument(
        "--fuzz-seeds",
        type=bounded_int(4, 1024),
        help="Number of rotating deterministic seeds (4..1024; default: 16, plus regression corpus).",
    )
    parser.add_argument(
        "--fuzz-seed",
        type=parse_fuzz_seed,
        help="Replay one generated interaction seed (decimal or 0x-prefixed hexadecimal, signed 64-bit).",
    )
    args = parser.parse_args()

    if shutil.which("java") is None:
        raise SystemExit("Java 17 is required. Install a JDK 17 and ensure java is on PATH.")
    if shutil.which("mvn") is None:
        raise SystemExit("Apache Maven is required. Install Maven and ensure mvn is on PATH.")

    java = subprocess.run(
        ["java", "-version"], cwd=ROOT, capture_output=True, text=True, check=True
    )
    java_version = java.stderr + java.stdout
    match = re.search(r'version "(\d+)', java_version)
    if match is None or int(match.group(1)) != 17:
        raise SystemExit(
            "This bench is validated with Java 17. Detected Java output:\n" + java_version
        )

    # Keep the one-command local entry point aligned with the repository's
    # required CI checks. A successful runtime bench must not silently skip
    # Python regressions or the independent architecture/protocol guards.
    run([sys.executable, "scripts/check_push1_led_safety.py"])
    run([sys.executable, "scripts/check_push1_led_brightness_contract.py"])
    run([sys.executable, "-m", "unittest", "discover", "-s", "tests/python", "-v"])
    run([sys.executable, "scripts/check_build_ownership.py"])
    run([sys.executable, "scripts/prepare_push1.py"])
    run([sys.executable, "scripts/verify_push1_manual_distribution.py"])
    run([sys.executable, "scripts/check_runtime_dependency_minimality.py"])
    run([sys.executable, "scripts/check_push1_color_palette.py"])
    run([sys.executable, "scripts/check_push1_sequencer_page_colors.py"])
    run([sys.executable, "scripts/check_source_ownership.py"])
    run([sys.executable, "scripts/check_engine_architecture.py"])
    run([sys.executable, "scripts/check_push1_menu_row_contract.py"])
    run([sys.executable, "scripts/verify_push1_assembly_reproducible.py"])
    run(["mvn", "--batch-mode", "--no-transfer-progress", "clean", "package"])
    run([sys.executable, "scripts/verify_push1.py"])
    test_command = [sys.executable, "scripts/test_push1_extension.py"]
    if args.gui:
        test_command.append("--gui")
    if args.fuzz_seed is not None:
        test_command.append(f"--fuzz-seed={args.fuzz_seed}")
    if args.fuzz_actions is not None:
        test_command.append(f"--fuzz-actions={args.fuzz_actions}")
    if args.fuzz_seeds is not None:
        test_command.append(f"--fuzz-seeds={args.fuzz_seeds}")
    run(test_command)

    print("\nAbleton Push 1 virtual test bench completed successfully.", flush=True)
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
