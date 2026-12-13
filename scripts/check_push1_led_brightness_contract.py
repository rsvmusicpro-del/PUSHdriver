#!/usr/bin/env python3
"""Guard the Push 1 LED output contract against unrelated brightness protocols."""
from pathlib import Path
import re

ROOT = Path(__file__).resolve().parents[1]
SETUP = ROOT / "vendor/DrivenByMoss/src/main/java/de/mossgrabers/controller/ableton/push/PushControllerSetup.java"
SURFACE = ROOT / "vendor/DrivenByMoss/src/main/java/de/mossgrabers/controller/ableton/push/controller/PushControlSurface.java"
COLORS = ROOT / "vendor/DrivenByMoss/src/main/java/de/mossgrabers/controller/ableton/push/controller/PushColorManager.java"


def brace_block(source: str, marker: str) -> str:
    start = source.find(marker)
    if start < 0:
        raise ValueError(f"Missing source marker: {marker}")
    opening = source.find("{", start)
    if opening < 0:
        raise ValueError(f"Missing opening brace after: {marker}")
    depth = 0
    for position in range(opening, len(source)):
        if source[position] == "{":
            depth += 1
        elif source[position] == "}":
            depth -= 1
            if depth == 0:
                return source[start:position + 1]
    raise ValueError(f"Unclosed source block after: {marker}")


def method_body(source: str, signature: str) -> str:
    return brace_block(source, signature)


def validate(setup: str, surface: str, colors: str) -> list[str]:
    errors = []
    marker = "if (this.configuration.isPush2 ())"
    try:
        separate_hardware_branch = brace_block(setup, marker)
    except ValueError as error:
        return [str(error)]

    after_branch = setup[setup.find(separate_hardware_branch) + len(separate_hardware_branch):]
    else_position = after_branch.find("else")
    if else_position < 0:
        errors.append("PushControllerSetup must retain a separate Push 1 observer branch.")
        push1_branch = ""
    else:
        try:
            push1_branch = brace_block(after_branch[else_position:], "else")
        except ValueError as error:
            errors.append(str(error))
            push1_branch = ""

    if "PushConfiguration.LED_BRIGHTNESS" not in separate_hardware_branch or "surface::sendLEDBrightness" not in separate_hardware_branch:
        errors.append("The upstream global-brightness observer must remain in its hardware-specific branch.")
    if "LED_BRIGHTNESS" in push1_branch or "sendLEDBrightness" in push1_branch:
        errors.append("The Push 1 observer branch must not register the unrelated global-brightness setting.")

    try:
        led_method = method_body(surface, "public void sendLEDBrightness ()")
        sysex_method = method_body(surface, "public void sendPush2SysEx (final int [] parameters)")
    except ValueError as error:
        errors.append(str(error))
        led_method = ""
        sysex_method = ""

    if "this.sendPush2SysEx" not in led_method or "6," not in led_method:
        errors.append("The existing global LED-brightness SysEx is not a Push 1 command.")
    if "F0 00 21 1D 01 01 " not in sysex_method:
        errors.append("The separate hardware SysEx header changed; re-audit before reusing this command.")

    expected_static = {
        "PUSH1_COLOR_RED_LO": "1",
        "PUSH1_COLOR_RED_HI": "4",
        "PUSH1_COLOR_ORANGE_LO": "7",
        "PUSH1_COLOR_ORANGE_HI": "10",
        "PUSH1_COLOR_YELLOW_LO": "13",
        "PUSH1_COLOR_YELLOW_MD": "16",
        "PUSH1_COLOR_GREEN_LO": "19",
        "PUSH1_COLOR_GREEN_HI": "22",
    }
    for name, value in expected_static.items():
        if re.search(rf"\b{name}\s*=\s*{value};", colors) is None:
            errors.append(f"Push 1 static LED palette mapping changed: {name} must remain {value}.")

    if "PUSH1_COLOR2_GREEN_HI" not in colors or "PUSH1_COLOR2_GREEN_LO" not in colors:
        errors.append("Push 1 second-row/pad RGB palette identifiers are missing.")
    if "protected static final int [] [] DEFAULT_PALETTE" not in colors:
        errors.append("The fixed Push 1 hardware palette declaration is missing.")

    return errors


def main() -> int:
    missing = [path for path in (SETUP, SURFACE, COLORS) if not path.is_file()]
    if missing:
        raise SystemExit("Missing pinned source file(s): " + ", ".join(str(path) for path in missing))
    errors = validate(
        SETUP.read_text(encoding="utf-8"),
        SURFACE.read_text(encoding="utf-8"),
        COLORS.read_text(encoding="utf-8"),
    )
    if errors:
        for error in errors:
            print("PUSH 1 LED OUTPUT CONTRACT ERROR: " + error)
        return 1
    print("PASS: Push 1 does not register the unrelated global LED-brightness command.")
    print("PASS: Push 1 LED output remains controlled by its static/RGB hardware palettes.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
