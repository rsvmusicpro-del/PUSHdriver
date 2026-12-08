#!/usr/bin/env python3
"""Run the complete Push 1 extension suite through the virtual hardware bench."""
from pathlib import Path
import argparse
import os
import subprocess
import sys
import tempfile


def bounded_int(minimum: int, maximum: int):
    """Validate the Java fuzz properties before compiling or launching tests."""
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


from run_virtual_push1 import parse_fuzz_seed


parser = argparse.ArgumentParser(description=__doc__)
parser.add_argument("--gui", action="store_true", help="Open the virtual Push 1 desktop.")
parser.add_argument("--fuzz-seed", type=parse_fuzz_seed, help="Replay one decimal or 0x-prefixed hexadecimal signed 64-bit seed.")
parser.add_argument("--fuzz-actions", type=bounded_int(64, 100000))
parser.add_argument("--fuzz-seeds", type=bounded_int(4, 1024))
args = parser.parse_args()

root = Path(__file__).resolve().parents[1]
extension = root / "target/PUSHdriver-19.2.2.jar"
api_candidates = (
    Path.home() / ".m2/repository/com/bitwig/extension-api/17/extension-api-17.jar",
    root / "maven-local-repository/com/bitwig/extension-api/17/extension-api-17.jar",
)
api = next((candidate for candidate in api_candidates if candidate.is_file()), None)
if not extension.is_file() or extension.stat().st_size == 0:
    raise SystemExit(f"Built extension is missing or empty: {extension}")
if api is None:
    raise SystemExit("Bitwig Extension API 17 JAR was not found in Maven's local repositories")

classpath = os.pathsep.join((str(extension), str(api)))
test_sources = (
    root / "tests/java/VirtualPush1MidiBench.java",
    root / "tests/java/VirtualPush1MidiConcurrencyTest.java",
    root / "tests/java/VirtualPush1Device.java",
    root / "tests/java/VirtualPush1DeviceTest.java",
    root / "tests/java/VirtualPush1DisplayLayoutTest.java",
    root / "tests/java/VirtualPush1ProtocolExhaustiveTest.java",
    root / "tests/java/VirtualPush1FirmwareVersionTest.java",
    root / "tests/java/VirtualPush1DisplayValueFormatterTest.java",
    root / "tests/java/VirtualPush1DisplayTextTest.java",
    root / "tests/java/VirtualPush1RuntimeTest.java",
    root / "tests/java/SequencerEngineTest.java",
    root / "tests/java/PageLeftBrowserNavigationTest.java",
    root / "tests/java/PushTrackScaleStateTest.java",
    root / "overrides/java/de/mossgrabers/controller/ableton/push/engine/Push1PadGrid.java",
    root / "tests/java/VirtualPush1Simulator.java",
    root / "overrides/java/de/mossgrabers/controller/ableton/push/controller/Push1DisplayProtocol.java",
    root / "overrides/java/de/mossgrabers/controller/ableton/push/controller/Push1DisplayLayout.java",
    root / "overrides/java/de/mossgrabers/controller/ableton/push/controller/Push1DisplayGlyphs.java",
)
with tempfile.TemporaryDirectory(prefix="pushdriver-virtual-bench-") as output:
    subprocess.run(
        ["javac", "-cp", classpath, "-d", output, *(str(source) for source in test_sources)],
        cwd=root, check=True,
    )
    runtime_classpath = os.pathsep.join((classpath, output))
    command = ["java"]
    if args.fuzz_seed is not None:
        command.append(f"-Dpush1.fuzz.seed={args.fuzz_seed}")
    if args.fuzz_actions is not None:
        command.append(f"-Dpush1.fuzz.actions={args.fuzz_actions}")
    if args.fuzz_seeds is not None:
        command.append(f"-Dpush1.fuzz.seeds={args.fuzz_seeds}")
    subprocess.run(["java", "-cp", runtime_classpath, "VirtualPush1MidiConcurrencyTest"], cwd=root, check=True)
    subprocess.run(["java", "-cp", runtime_classpath, "SequencerEngineTest"], cwd=root, check=True)
    subprocess.run(["java", "-cp", runtime_classpath, "PageLeftBrowserNavigationTest"], cwd=root, check=True)
    subprocess.run(["java", "-cp", runtime_classpath, "PushTrackScaleStateTest"], cwd=root, check=True)
    command.extend(["-cp", runtime_classpath, "VirtualPush1RuntimeTest"])
    if args.gui:
        command.append("--gui")
    subprocess.run(command, cwd=root, check=True)
