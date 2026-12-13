#!/usr/bin/env python3
"""Run the complete Push 1 extension suite through the virtual hardware bench."""
from pathlib import Path
import argparse
import os
import subprocess
import sys
import tempfile
import zipfile


from run_virtual_push1 import bounded_int, parse_fuzz_seed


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

# LGPLv3 combined-work notices must travel with the installable extension.
with zipfile.ZipFile(extension) as package:
    required_notices = ("META-INF/LICENSE", "META-INF/GPL-3.0.txt", "META-INF/NOTICE")
    missing_notices = [name for name in required_notices if name not in package.namelist()]
    if missing_notices:
        raise SystemExit(f"Extension is missing license notices: {missing_notices}")
    notice = package.read("META-INF/NOTICE").decode("utf-8")
    if "DrivenByMoss 19.2.2" not in notice or "LGPL version 3.0" not in notice:
        raise SystemExit("Extension license notice does not identify the upstream framework and license")
    if b"GNU LESSER GENERAL PUBLIC LICENSE" not in package.read("META-INF/LICENSE"):
        raise SystemExit("Extension does not contain the upstream LGPL-3.0 license text")
    if b"GNU GENERAL PUBLIC LICENSE" not in package.read("META-INF/GPL-3.0.txt"):
        raise SystemExit("Extension does not contain the GPL-3.0 license text")

    # The Push 1 package must not contain expressive-MIDI/MPE implementation symbols.
    forbidden_symbols = (
        b"configureMPE", b"sendMPEPitchbendRange", b"enableMPE",
        b"setMPEPitchBendSensitivity", b"setUseExpressiveMidi",
        b"isMPEEnabled", b"mpePitchBendSensitivity", b"PARAMETER_MPE_",
        b"DATA_ENTRY_MPE",
    )
    offenders = []
    for name in package.namelist():
        if name.endswith(".class"):
            class_bytes = package.read(name)
            for symbol in forbidden_symbols:
                if symbol in class_bytes:
                    offenders.append(f"{name}: {symbol.decode('ascii')}")
    if offenders:
        raise SystemExit("Unsupported expressive-MIDI symbols found in Push 1 package: " + ", ".join(offenders))

classpath = os.pathsep.join((str(extension), str(api)))
test_sources = (
    root / "tests/java/BitwigApi17SurfaceInventoryTest.java",
    root / "tests/java/VirtualPush1MidiBench.java",
    root / "tests/java/VirtualPush1MidiConcurrencyTest.java",
    root / "tests/java/Push1MidiMessageTest.java",
    root / "tests/java/Push1MidiChannelSafetyTest.java",
    root / "tests/java/Push1EncoderRelativeTest.java",
    root / "tests/java/Push1SignalProcessingTest.java",
    root / "tests/java/Push1VisualDiffMidiOutputTest.java",
    root / "tests/java/VirtualPush1Device.java",
    root / "tests/java/VirtualPush1DeviceTest.java",
    root / "tests/java/VirtualPush1DisplayLayoutTest.java",
    root / "tests/java/VirtualPush1ProtocolExhaustiveTest.java",
    root / "tests/java/VirtualPush1FirmwareVersionTest.java",
    root / "tests/java/VirtualPush1DisplayValueFormatterTest.java",
    root / "tests/java/VirtualPush1DisplayTextTest.java",
    root / "tests/java/VirtualPush1RuntimeTest.java",
    root / "tests/java/SequencerEngineTest.java",
    root / "tests/java/Push1MusicalMathTest.java",
    root / "tests/java/PageLeftBrowserNavigationTest.java",
    root / "tests/java/PushTrackScaleStateTest.java",
    root / "tests/java/TrackStateStoreTest.java",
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
    subprocess.run(
        [
            "java", "-cp", runtime_classpath, "BitwigApi17SurfaceInventoryTest",
            str(api), str(root / "target/api17-surface.tsv"),
        ],
        cwd=root, check=True,
    )
    command = ["java"]
    if args.fuzz_seed is not None:
        command.append(f"-Dpush1.fuzz.seed={args.fuzz_seed}")
    if args.fuzz_actions is not None:
        command.append(f"-Dpush1.fuzz.actions={args.fuzz_actions}")
    if args.fuzz_seeds is not None:
        command.append(f"-Dpush1.fuzz.seeds={args.fuzz_seeds}")
    subprocess.run(["java", "-cp", runtime_classpath, "VirtualPush1MidiConcurrencyTest"], cwd=root, check=True)
    subprocess.run(["java", "-cp", runtime_classpath, "Push1MidiMessageTest"], cwd=root, check=True)
    subprocess.run(["java", "-cp", runtime_classpath, "Push1MidiChannelSafetyTest"], cwd=root, check=True)
    subprocess.run(["java", "-cp", runtime_classpath, "Push1EncoderRelativeTest"], cwd=root, check=True)
    subprocess.run(["java", "-cp", runtime_classpath, "Push1SignalProcessingTest"], cwd=root, check=True)
    subprocess.run(["java", "-cp", runtime_classpath, "Push1VisualDiffMidiOutputTest"], cwd=root, check=True)
    subprocess.run(["java", "-cp", runtime_classpath, "SequencerEngineTest"], cwd=root, check=True)
    subprocess.run(["java", "-cp", runtime_classpath, "Push1MusicalMathTest"], cwd=root, check=True)
    subprocess.run(["java", "-cp", runtime_classpath, "PageLeftBrowserNavigationTest"], cwd=root, check=True)
    subprocess.run(["java", "-cp", runtime_classpath, "PushTrackScaleStateTest"], cwd=root, check=True)
    subprocess.run(["java", "-cp", runtime_classpath, "TrackStateStoreTest"], cwd=root, check=True)
    command.extend(["-cp", runtime_classpath, "VirtualPush1RuntimeTest"])
    if args.gui:
        command.append("--gui")
    subprocess.run(command, cwd=root, check=True)
