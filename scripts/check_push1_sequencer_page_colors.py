#!/usr/bin/env python3
"""Verify Push 1 keeps the original DrivenByMoss sequencer page LED palette."""
from pathlib import Path

source_path = Path("src/main/java/de/mossgrabers/controller/ableton/push/controller/PushColorManager.java")
if not source_path.is_file():
    raise SystemExit(f"Missing assembled Push 1 source: {source_path}")
source = source_path.read_text()

# These are the original upstream mappings. Keep the Push 2 side of each
# conditional untouched and restore only the Push 1 side.
expected = {
    "COLOR_PAGE": "this.registerColorIndex (AbstractSequencerView.COLOR_PAGE, isPush2 ? PUSH2_COLOR2_WHITE : PUSH1_COLOR2_WHITE);",
    "COLOR_ACTIVE_PAGE": "this.registerColorIndex (AbstractSequencerView.COLOR_ACTIVE_PAGE, isPush2 ? PUSH2_COLOR2_GREEN : PUSH1_COLOR2_GREEN);",
    "COLOR_SELECTED_PAGE": "this.registerColorIndex (AbstractSequencerView.COLOR_SELECTED_PAGE, isPush2 ? PUSH2_COLOR2_OCEAN_HI : PUSH1_COLOR2_OCEAN_HI);",
}
for key, line in expected.items():
    if line not in source:
        raise SystemExit(f"Push 1 {key} must retain the original DrivenByMoss mapping")

print("PASS: Push 1 page row uses the original white / green / ocean palette.")
print("PASS: Push 2 page-state mappings remain unchanged.")
print("PASS: all three page-state registrations remain present.")
