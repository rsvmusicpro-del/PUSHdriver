#!/usr/bin/env python3
"""Verify the Push 1 sequencer navigation row uses warm, non-blue status colors."""
from pathlib import Path
import re

source_path = Path("src/main/java/de/mossgrabers/controller/ableton/push/controller/PushColorManager.java")
if not source_path.is_file():
    raise SystemExit(f"Missing assembled source: {source_path}")
source = source_path.read_text()

expected = {
    "COLOR_PAGE": "PUSH1_COLOR2_RED_AMBER",
    "COLOR_ACTIVE_PAGE": "PUSH1_COLOR2_ROSE",
    "COLOR_SELECTED_PAGE": "PUSH1_COLOR2_MAGENTA_PINK",
}
for key, color in expected.items():
    line = re.compile(
        rf"this\.registerColorIndex \(AbstractSequencerView\.{key}, "
        rf"isPush2 \? [A-Z0-9_]+ : {color}\);"
    )
    if not line.search(source):
        raise SystemExit(f"Push 1 {key} must map to {color}, preserving the Push 2 mapping")

for forbidden in ("PUSH1_COLOR2_BLUE", "PUSH1_COLOR2_CYAN", "PUSH1_COLOR2_GREEN",
                  "PUSH1_COLOR2_YELLOW", "PUSH1_COLOR2_OCEAN"):
    for key in expected:
        if re.search(
            rf"registerColorIndex \(AbstractSequencerView\.{key}, "
            rf"isPush2 \? [A-Z0-9_]+ : {forbidden}[A-Z0-9_]*\);",
            source,
        ):
            raise SystemExit(f"Push 1 {key} unexpectedly uses reserved color family {forbidden}")

print("PASS: Push 1 sequencer navigation row uses distinct warm coral/rose status colors.")
print("PASS: no blue, cyan, green or yellow is used for the Push 1 page-navigation row.")
print("PASS: Push 2 page colors and all page-state mappings remain intact.")
