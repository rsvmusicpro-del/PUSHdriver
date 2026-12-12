#!/usr/bin/env python3
"""Verify that the pinned Ableton Push Device implementation keeps the Push 1 LED rows distinct."""
from pathlib import Path

from push1_led_safety import find_forbidden_static_row_colors

ROOT = Path(__file__).resolve().parents[1]
DEVICE_OVERRIDES = ROOT / "overrides/java/de/mossgrabers/controller/ableton/push/mode/device"
UPSTREAM_DEVICE = ROOT / "vendor/DrivenByMoss/src/main/java/de/mossgrabers/controller/ableton/push/mode/device/DeviceParamsMode.java"


def section(source: str, start: str, end: str, label: str) -> str:
    begin = source.find(start)
    if begin < 0:
        raise SystemExit(f"{label}: section start not found")
    finish = source.find(end, begin)
    if finish < 0:
        raise SystemExit(f"{label}: section end not found")
    return source[begin:finish]


# The production Device implementation must come from the pinned upstream
# Ableton Push controller. Project overrides here previously reversed ROW1
# and ROW2 and mixed RGB palette values with the Push 1 static CC palette.
for name in ("DeviceParamsMode.java", "DeviceChainsMode.java", "DeviceBrowserMode.java"):
    if (DEVICE_OVERRIDES / name).exists():
        raise SystemExit(f"Conflicting project Device/Browser override remains: {name}")

if not UPSTREAM_DEVICE.exists():
    raise SystemExit("Pinned vendored DeviceParamsMode.java is missing; verify vendor/DrivenByMoss")

source = UPSTREAM_DEVICE.read_text(encoding="utf-8")
first_row = section(
    source,
    "int index = this.isButtonRow (0, buttonID);",
    "index = this.isButtonRow (1, buttonID);",
    "Ableton Device first-row selector LED mapping",
)
for forbidden in find_forbidden_static_row_colors(first_row):
    raise SystemExit(f"Push 1 static ROW1 uses RGB/blink palette identifier: {forbidden}")

# Exercise the exact predicate used by the production guard, including a
# safe control and each forbidden token. This fails if the predicate stops
# detecting a token or begins rejecting ordinary static palette identifiers.
forbidden_sample = "return PushColorManager.PUSH1_COLOR2_BLUE_HI;"
if "PUSH1_COLOR2_" not in find_forbidden_static_row_colors(forbidden_sample):
    raise SystemExit("Guard self-test failed: RGB palette identifier was not detected")
forbidden_sample = "return PushColorManager.BUTTON_COLOR2_ON;"
if "BUTTON_COLOR2_ON" not in find_forbidden_static_row_colors(forbidden_sample):
    raise SystemExit("Guard self-test failed: blink-on identifier was not detected")
forbidden_sample = "return PushColorManager.BUTTON_COLOR2_OFF;"
if "BUTTON_COLOR2_OFF" not in find_forbidden_static_row_colors(forbidden_sample):
    raise SystemExit("Guard self-test failed: blink-off identifier was not detected")
if find_forbidden_static_row_colors("return PushColorManager.PUSH_YELLOW_HI;"):
    raise SystemExit("Guard self-test failed: a valid static palette identifier was rejected")

# DeviceParamsMode remains upstream-owned. Its Push 1 RGB adaptation is
# deliberately applied by prepare_push1.py during assembly, so validate that
# reproducible patch recipe before assembly rather than expecting it in the
# pristine vendored source.
prepare_source = (ROOT / "scripts/prepare_push1.py").read_text(encoding="utf-8")
second_row = section(
    prepare_source,
    "final int off",
    "# Align the Push 1 physical button rows",
    "Push 1 Device second-row RGB patch recipe",
)
expected_colors = (
    "PUSH1_COLOR2_GREEN_HI", "PUSH1_COLOR2_GREEN_LO",
    "PUSH1_COLOR2_BLUE_HI", "PUSH1_COLOR2_BLUE_LO",
    "PUSH1_COLOR2_MAGENTA_HI", "PUSH1_COLOR2_MAGENTA_LO",
    "PUSH1_COLOR2_AMBER_HI", "PUSH1_COLOR2_AMBER_LO",
    "PUSH1_COLOR2_YELLOW_HI", "PUSH1_COLOR2_YELLOW_LO",
    "PUSH1_COLOR2_RED_HI", "PUSH1_COLOR2_RED_LO",
    "PUSH1_COLOR2_ORCHID_HI", "PUSH1_COLOR2_ORCHID_LO",
    "PUSH1_COLOR2_WHITE",
)
for color in expected_colors:
    if color not in second_row:
        raise SystemExit(f"Push 1 Device ROW2 is missing its assigned color: {color}")
for expected in (
    "cd.isEnabled () ? greenOn : greenOff",
    "cd.isParameterPageSectionVisible () ? blueOn : blueOff",
    "cd.isExpanded () ? magentaOn : magentaOff",
    "isActive (Modes.DEVICE_CHAINS) ? orangeOn : orangeOff",
    "this.showDevices ? yellowOff : yellowOn",
    "cd.isPinned () ? redOn : redOff",
    "cd.isWindowOpen () ? violetOn : violetOff",
    "return white;",
):
    if expected not in second_row:
        raise SystemExit(f"Push 1 Device ROW2 state mapping is incorrect: {expected}")

print("Push 1 Device LED safety passed: native Ableton row mapping is used and static ROW1 contains no RGB/blink identifiers.")
