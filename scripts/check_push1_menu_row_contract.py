#!/usr/bin/env python3
"""Verify Push 1 menu row actions match the upper/lower LCD halves."""
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
MODE = ROOT / "src/main/java/de/mossgrabers/controller/ableton/push/mode"


def read(name: str) -> str:
    path = MODE / name
    if not path.is_file():
        raise SystemExit(f"Missing assembled mode: {path}")
    return path.read_text()


def method(source: str, signature: str) -> str:
    start = source.find(signature)
    if start < 0:
        raise AssertionError(f"Missing method: {signature}")
    brace = source.find("{", start)
    depth = 0
    for pos in range(brace, len(source)):
        if source[pos] == "{":
            depth += 1
        elif source[pos] == "}":
            depth -= 1
            if depth == 0:
                return source[start:pos + 1]
    raise AssertionError(f"Unclosed method: {signature}")


def require(condition: bool, message: str) -> None:
    if not condition:
        raise AssertionError(message)


note = read("NoteViewSelectMode.java")
expected_top = """    private static final Views [] VIEWS_TOP =
    {
        Views.SEQUENCER,
        Views.POLY_SEQUENCER,
        Views.DRUM,
        Views.DRUM4,
        Views.DRUM8,
        Views.RAINDROPS,
        Views.CHORDS_2,
        null
    };"""
expected_bottom = """    private static final Views [] VIEWS     =
    {
        Views.PLAY,
        Views.CHORDS,
        Views.PIANO,
        Views.DRUM64,
        null,
        null,
        Views.CLIP_LENGTH,
        Views.PRG_CHANGE
    };"""
require(expected_top in note, "Note menu upper-row choices must match the requested eight-button layout")
require(expected_bottom in note, "Note menu lower row must preserve Play/Chords/Piano/Drum64 and fixed tools")
note_display = method(note, "public void updateDisplay1")
require("VIEWS_TOP[i]" in note_display and "display.setCell (0, i" in note_display,
        "Note menu upper LCD labels must follow the upper-row view mapping")
require("VIEWS[i]" in note_display and "display.setCell (3, i" in note_display,
        "Note menu lower LCD labels must preserve the lower-row mapping")
views_source = (ROOT / "src/main/java/de/mossgrabers/framework/view/Views.java").read_text()
setup_source = (ROOT / "src/main/java/de/mossgrabers/controller/ableton/push/PushControllerSetup.java").read_text()
require("RAINDROPS" in views_source and "VIEW_NAMES.put (NAME_RAINDROPS, RAINDROPS)" in views_source,
        "Raindrops must remain a registered framework view")
require("viewManager.register (Views.RAINDROPS, new RaindropsView (surface, this.model));" in setup_source and "viewManager.register (Views.CHORDS_2, new Chords2View (surface, this.model));" in setup_source,
        "Raindrops must remain registered in the Push controller")
require("this.activateView (VIEWS_TOP[index]);" in method(note, "public void onFirstRow"),
        "Note View Select Row 1 must select the upper display choices")
require("this.activateView (VIEWS[index]);" in method(note, "public void onSecondRow"),
        "Note View Select Row 2 must select the lower display choices")
note_colors = method(note, "public String getButtonColorID")
require("isButtonRow (0, buttonID)" in note_colors.split("index = this.isButtonRow (1", 1)[0]
        and "VIEWS_TOP[index]" in note_colors.split("index = this.isButtonRow (1", 1)[0],
        "Note View Select Row 1 LED feedback must describe upper choices")
require("VIEWS[index]" in note_colors.split("index = this.isButtonRow (1", 1)[1],
        "Note View Select Row 2 LED feedback must describe lower choices")

require(note_colors.count("PushColorManager.PUSH_GREEN_HI") == 2
        and note_colors.count("PushColorManager.PUSH_YELLOW_LO") == 2,
        "Available Note View Select modes must be vivid green and the selected mode dim yellow")
require("AbstractMode.BUTTON_COLOR_HI" not in note_colors
        and "AbstractFeatureGroup.BUTTON_COLOR_ON" not in note_colors,
        "Note View Select must not fall back to the generic medium-yellow/low-green palette")

# Push 1 hardware geometry: ROW1 is the upper button bank nearest the LCD;
# ROW2 is the lower bank. Keep this distinct from assumptions based on Push 2.
require("new ButtonRowModeCommand<> (0, i" in setup_source
        and "new ButtonRowModeCommand<> (1, i" in setup_source,
        "Push 1 physical button banks must keep their row 0 / row 1 command IDs")
require("surface.getButton (ButtonID.ROW1_1).setBounds (32.57639592970192, 43.44862211964502"
        in setup_source
        and "surface.getButton (ButtonID.ROW2_1).setBounds (32.57639592970192, 51.6242466465187"
        in setup_source,
        "Push 1 upper/lower button geometry must match the expected physical row mapping")
require(note.count("this.activateView (VIEWS_TOP[index])") == 1
        and note.count("this.activateView (VIEWS[index])") == 1,
        "Each Note menu physical row must have exactly one matching selection handler")

session = read("SessionViewSelectMode.java")
require("display.setCell (0, i" in method(session, "public void updateDisplay1"),
        "Session view choices must be drawn in the upper LCD row")
require("display.setCell (3, 6, \"Markers\")" in method(session, "public void updateDisplay1")
        and "display.setCell (3, 7" in method(session, "public void updateDisplay1"),
        "Markers and Clips must remain in the lower LCD row")
require("setActive (Modes.MARKERS)" in method(session, "public void onSecondRow")
        and "toggleScenesClipMode" in method(session, "public void onSecondRow"),
        "Session lower-half actions must be handled by Row 2")
require("isButtonRow (0, buttonID)" in method(session, "public String getButtonColorID")
        and "isButtonRow (1, buttonID)" in method(session, "public String getButtonColorID"),
        "Session LED feedback must be split across the two physical rows")

scales = read("ScalesMode.java")
require("setScaleOffsetByIndex (index - 1)" in method(scales, "public void onFirstRow"),
        "Scales Row 1 must select the upper base-note choices")
require("setScaleOffsetByIndex (index + 5)" in method(scales, "public void onSecondRow"),
        "Scales Row 2 must select the lower base-note choices")
require("offset == index - 1" in method(scales, "public int getButtonColor")
        and "offset == index + 5" in method(scales, "public int getButtonColor"),
        "Scales LED feedback must follow the relocated base-note choices")

fixed = read("FixedMode.java")
require("this.newCommands[index].execute ()" in method(fixed, "public void onFirstRow"),
        "Fixed Length Row 1 must execute the upper Create Clip choices")
require("setNewClipLength (index)" in method(fixed, "public void onSecondRow"),
        "Fixed Length Row 2 must select the lower New Clip Length choices")
require("isButtonRow (1, buttonID)" in method(fixed, "public int getButtonColor"),
        "Fixed Length selection LED must be on Row 2")

quantize = read("QuantizeMode.java")
require("setTemporary (Modes.GROOVE)" in method(quantize, "public void onFirstRow"),
        "Quantize Row 1 must open the upper Groove choice")
require("setRecordQuantizationGrid" in method(quantize, "public void onSecondRow")
        and "toggleRecordQuantizationNoteLength" in method(quantize, "public void onSecondRow"),
        "Quantize Row 2 must control the lower Record Quantize choices")
quantize_colors = method(quantize, "public String getButtonColorID")
require("isButtonRow (1, buttonID)" in quantize_colors.split("index = this.isButtonRow (0", 1)[0],
        "Quantize lower-choice LED feedback must be on Row 2")


# Add Track LCD halves and physical button rows must agree. The upstream display
# layout remains unchanged: Instrument is upper; Audio/Effect is lower.
add_track = read("track/AddTrackMode.java")
first_row = method(add_track, "public void onFirstRow")
second_row = method(add_track, "public void onSecondRow")
colors = method(add_track, "public int getButtonColor")
require("ChannelType.INSTRUMENT" in first_row and "getInstrumentFavorite" in first_row,
        "Add Track Row 1 must select the upper Instrument choices")
require("ChannelType.AUDIO" not in first_row and "ChannelType.EFFECT" not in first_row,
        "Add Track Row 1 must not select lower Audio/Effect choices")
require("ChannelType.AUDIO" in second_row and "ChannelType.EFFECT" in second_row
        and "getAudioFavorite" in second_row and "getEffectFavorite" in second_row,
        "Add Track Row 2 must select the lower Audio/Effect choices")
require("ChannelType.INSTRUMENT" not in second_row,
        "Add Track Row 2 must not select upper Instrument choices")
first_colors = colors.split("index = this.isButtonRow (1", 1)[0]
second_colors = colors.split("index = this.isButtonRow (1", 1)[1]
require("isButtonRow (0" in first_colors and "PUSH1_COLOR_YELLOW_MD" in first_colors
        and "PUSH1_COLOR2_" not in first_colors,
        "Add Track upper Instrument Row 1 LEDs must use the Push 1 static palette")
require("PUSH1_COLOR2_GREEN_HI" in second_colors
        and "PUSH1_COLOR2_GREEN_LO" in second_colors
        and "PUSH1_COLOR2_AMBER_HI" in second_colors
        and "PUSH1_COLOR2_AMBER_LO" in second_colors
        and "PUSH2_COLOR2_GREEN_HI" in second_colors
        and "PUSH2_COLOR2_GREEN_LO" in second_colors
        and "PUSH2_COLOR2_AMBER_HI" in second_colors
        and "PUSH2_COLOR2_AMBER_LO" in second_colors,
        "Add Track lower Audio/Effect Row 2 LEDs must use vivid green and orange palette levels on both controllers")



# Device parameters have a deliberate two-protocol split: the upper selector
# row uses Push 1's static CC palette; only the lower RGB action row may use
# PUSH1_COLOR2_* SysEx palette entries. This catches the historical row swap
# and the invalid use of RGB palette IDs on the static CC output.
device = read("device/DeviceParamsMode.java")
device_colors = method(device, "public int getButtonColor")
device_upper = device_colors.split("index = this.isButtonRow (1", 1)[0]
device_lower = device_colors.split("index = this.isButtonRow (1", 1)[1]
require("PUSH_ORANGE_HI" in device_upper and "PUSH_YELLOW_LO" in device_upper
        and "PUSH_BLACK" in device_upper
        and "PUSH1_COLOR2_" not in device_upper and "PUSH2_COLOR2_" not in device_upper,
        "Device Row 1 selectors must use only the static Push 1 CC palette")
for color in ("GREEN_HI", "GREEN_LO", "BLUE_HI", "BLUE_LO",
               "MAGENTA_HI", "MAGENTA_LO", "AMBER_HI", "AMBER_LO",
               "YELLOW_HI", "YELLOW_LO", "RED_HI", "RED_LO",
               "ORCHID_HI", "ORCHID_LO", "WHITE", "BLACK"):
    require(f"PUSH1_COLOR2_{color}" in device_lower,
            f"Device Row 2 action palette is missing the Push 1 {color} state")
for action, on_color, off_color in (
    ("isEnabled", "greenOn", "greenOff"),
    ("isParameterPageSectionVisible", "blueOn", "blueOff"),
    ("isExpanded", "magentaOn", "magentaOff"),
    ("DEVICE_CHAINS", "orangeOn", "orangeOff"),
    ("showDevices", "yellowOff", "yellowOn"),
    ("isPinned", "redOn", "redOff"),
    ("isWindowOpen", "violetOn", "violetOff"),
):
    require(action in device_lower and on_color in device_lower and off_color in device_lower,
            f"Device Row 2 {action} must use its dedicated on/off color pair")
require("return white" in device_lower and "return off" in device_lower,
        "Device Row 2 info and unavailable states must remain white and black")

# Device Chains uses the upper static row for slot-chain selectors and leaves
# the lower action row to the inherited Device Parameters mode.
chains = read("device/DeviceChainsMode.java")
chains_colors = method(chains, "public int getButtonColor")
require("isButtonRow (0, buttonID)" in chains_colors
        and "PUSH1_COLOR_YELLOW_LO" in chains_colors
        and "PUSH1_COLOR_BLACK" in chains_colors
        and "getSlotChains ()" in chains_colors,
        "Device Chains Row 1 must use static yellow/off feedback for existing slot chains")

# Browser filter-column navigation lives on the upper static row; its lower
# row mirrors the eight LCD item selectors. Shift+ROW1-8 previews only when
# the API-17 host advertises preview support.
browser = read("device/DeviceBrowserMode.java")
browser_colors = method(browser, "public String getButtonColorID")
browser_upper = browser_colors.split("index = this.isButtonRow (1", 1)[0]
browser_lower = browser_colors.split("index = this.isButtonRow (1", 1)[1]
require("isButtonRow (0, buttonID)" in browser_upper
        and "getFilterColumn (index)" in browser_upper,
        "Browser Row 1 must indicate the upper filter-column selectors")
require("index = this.isButtonRow (1, buttonID)" in browser_colors
        and "getFilterColumn (index)" in browser_lower,
        "Browser Row 2 must indicate the lower item-selector row")
require("PUSH_ORANGE_HI" in browser_upper and "PUSH_ORANGE_LO" in browser_upper,
        "Browser preview must use the static orange on/off pair on Row 1")
require("AbstractMode.BUTTON_COLOR2_ON" in browser_lower,
        "Browser Row 2 active items must use the RGB-row color contract")

# The CLIP button retains its standard Clip-mode LED state.
require('ButtonID.CLIP, "Clip"' in setup_source
        and "modeManager.isActive (Modes.CLIP)" in setup_source
        and "isArrangerEditMode" not in setup_source,
        "The dedicated CLIP LED must reflect only the active Clip mode")


# Ribbon's Push 1 LCD halves and physical button rows must be one-to-one.
# Push 2 intentionally retains the upstream row interaction and colors.
ribbon = read("RibbonMode.java")
ribbon_first = method(ribbon, "public void onFirstRow")
ribbon_second = method(ribbon, "public void onSecondRow")
require("if (this.isPush2)" in ribbon_first and "setRibbonModeCC" in ribbon_first
        and "setRibbonNoteRepeat" in ribbon_first,
        "Push 1 ROW1 must select the upper CC and Note Repeat display choices")
require("if (this.isPush2)" in ribbon_second and "setRibbonMode (index)" in ribbon_second
        and "getModeManager ().restore ()" in ribbon_second,
        "Push 1 ROW2 must select the lower Function display choices")
ribbon_colors = method(ribbon, "public String getButtonColorID")
push1_colors = ribbon_colors.split("int index = this.isButtonRow (0, buttonID);", 1)[0]
require("PUSH_ORANGE_HI" in push1_colors and "PUSH_ORANGE_LO" in push1_colors
        and "PUSH_RED_HI" in push1_colors and "PUSH_RED_LO" in push1_colors,
        "Push 1 upper CC/Note Repeat choices must use distinct orange/red static palettes")
require("PUSH_WHITE_2" in push1_colors and "PUSH_GREEN_2" in push1_colors,
        "Push 1 lower Function choices must use the green/white RGB palette")
require("if (!this.isPush2)" in ribbon_colors and "AbstractMode.BUTTON_COLOR_HI" in ribbon_colors,
        "Push 2 Ribbon LED behavior must remain on its original code path")

print("PASS: Ribbon, Add Track, Note View Select, Session View Select, Scales, Fixed Length, Quantize, Device and Browser row/color contracts")
