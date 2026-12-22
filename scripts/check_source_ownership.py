#!/usr/bin/env python3
"""Enforce one reviewed owner for each Push mode and assembled Java type."""
from pathlib import Path
import re, subprocess, sys
ROOT=Path(__file__).resolve().parents[1]
UPSTREAM=ROOT/"vendor/DrivenByMoss"
sys.path.insert(0, str(ROOT / "scripts"))
from vendor_drivenbymoss import verify_vendor
ASSEMBLED=ROOT/"src/main/java"
EXPECTED="013620c1330cdcf896e96ef8fdc8a2123e4fce6a"
OVERRIDE_ALLOWLIST={
"de/mossgrabers/controller/ableton/push/command/trigger/PageLeftCommand.java",
"de/mossgrabers/controller/ableton/push/command/trigger/PageRightCommand.java",
"de/mossgrabers/controller/ableton/push/command/trigger/PushCursorCommand.java",
"de/mossgrabers/controller/ableton/push/command/trigger/PushNewCommand.java",
"de/mossgrabers/controller/ableton/push/controller/Push1DisplayGlyphs.java",
"de/mossgrabers/controller/ableton/push/controller/Push1DisplayLayout.java",
"de/mossgrabers/controller/ableton/push/controller/Push1DisplayProtocol.java",
"de/mossgrabers/controller/ableton/push/controller/Push1DisplayText.java",
"de/mossgrabers/controller/ableton/push/controller/Push1DisplayValueFormatter.java",
"de/mossgrabers/controller/ableton/push/controller/Push1FirmwareVersion.java",
"de/mossgrabers/controller/ableton/push/controller/Push1RelativeValueChanger.java",
"de/mossgrabers/controller/ableton/push/controller/Push1SignalProcessing.java",
"de/mossgrabers/controller/ableton/push/controller/Push1VisualDiffMidiOutput.java",
"de/mossgrabers/controller/ableton/push/controller/PushControlSurface.java",
"de/mossgrabers/controller/ableton/push/PushControllerSetup.java",
"de/mossgrabers/controller/ableton/push/PushConfiguration.java",
"de/mossgrabers/controller/ableton/push/controller/Push1VisualDiffMidiOutput.java",
"de/mossgrabers/controller/ableton/push/controller/PushControlSurface.java",
"de/mossgrabers/framework/daw/midi/Push1MidiMessage.java",
"de/mossgrabers/controller/ableton/push/controller/PushTrackScaleState.java",
"de/mossgrabers/controller/ableton/push/engine/Push1PadGrid.java",
"de/mossgrabers/controller/ableton/push/engine/sequencer/SequencerEngine.java",
"de/mossgrabers/controller/ableton/push/engine/sequencer/AbstractSequencerEngine.java",
"de/mossgrabers/controller/ableton/push/engine/sequencer/ClassicSequencerEngine.java",
"de/mossgrabers/controller/ableton/push/engine/sequencer/PolySequencerEngine.java",
"de/mossgrabers/controller/ableton/push/engine/sequencer/Push1RhythmicMath.java",
"de/mossgrabers/framework/scale/ScaleGrid.java",
"de/mossgrabers/controller/ableton/push/view/PolySequencerView.java",
"de/mossgrabers/controller/ableton/push/view/RaindropsView.java",
"de/mossgrabers/controller/ableton/push/view/Chords2View.java",
"de/mossgrabers/controller/ableton/push/view/SequencerView.java",
"de/mossgrabers/bitwig/controller/ableton/push/Push1ControllerExtensionDefinition.java",
"io/pushdriver/bitwig/Push1ControllerExtension.java",
"de/mossgrabers/framework/view/TrackStateStore.java",
}
PATCH_TARGET_ALLOWLIST={
"de/mossgrabers/controller/ableton/push/command/trigger/AccentCommand.java",
"de/mossgrabers/framework/daw/midi/DeviceInquiry.java",
"de/mossgrabers/framework/daw/midi/AbstractMidiOutput.java",
"de/mossgrabers/framework/daw/midi/IMidiOutput.java",
"de/mossgrabers/framework/daw/midi/INoteInput.java",
"de/mossgrabers/framework/daw/midi/AbstractNoteInput.java",
"de/mossgrabers/bitwig/framework/midi/NoteInputImpl.java",
"de/mossgrabers/bitwig/framework/midi/MidiOutputImpl.java",
"de/mossgrabers/framework/featuregroup/AbstractMode.java",
"de/mossgrabers/controller/ableton/push/controller/PushControlSurface.java",
"de/mossgrabers/controller/ableton/push/mode/device/DeviceLayerMode.java",
"de/mossgrabers/controller/ableton/push/mode/device/DeviceChainsMode.java",
"de/mossgrabers/controller/ableton/push/mode/NoteMode.java",
"de/mossgrabers/controller/ableton/push/mode/track/AbstractTrackMode.java",
"de/mossgrabers/controller/ableton/push/mode/device/DeviceParamsMode.java",
"de/mossgrabers/controller/ableton/push/mode/ConfigurationMode.java",
"de/mossgrabers/framework/view/AbstractChordView.java",
"de/mossgrabers/framework/view/sequencer/AbstractSequencerView.java",
"de/mossgrabers/framework/view/sequencer/AbstractPolySequencerView.java",
"de/mossgrabers/framework/view/sequencer/AbstractDrumView.java",
"de/mossgrabers/framework/view/sequencer/AbstractDrumLaneView.java",
"de/mossgrabers/controller/ableton/push/controller/PushColorManager.java",
"de/mossgrabers/framework/daw/DAWColor.java",
"de/mossgrabers/framework/view/ColorView.java",
"de/mossgrabers/framework/controller/display/AbstractTextDisplay.java",
"de/mossgrabers/framework/view/PianoViewHelper.java",
"de/mossgrabers/controller/ableton/push/controller/Push1Display.java",
"de/mossgrabers/controller/ableton/push/command/pitchbend/TouchstripCommand.java",
"de/mossgrabers/framework/controller/AbstractControllerSetup.java",
"de/mossgrabers/controller/ableton/push/mode/NoteRepeatMode.java",
"de/mossgrabers/controller/ableton/push/mode/SessionMode.java",
"de/mossgrabers/controller/ableton/push/mode/MarkerMode.java",
"de/mossgrabers/controller/ableton/push/mode/track/MasterMode.java",
"de/mossgrabers/controller/ableton/push/view/DrumView.java",
"de/mossgrabers/framework/view/AbstractDrum64View.java",
"de/mossgrabers/controller/ableton/push/PushControllerSetup.java",
"de/mossgrabers/controller/ableton/push/mode/RibbonMode.java",
"de/mossgrabers/controller/ableton/push/PushConfiguration.java",
"de/mossgrabers/controller/ableton/push/mode/NoteViewSelectMode.java",
"de/mossgrabers/framework/view/Views.java",
"de/mossgrabers/controller/ableton/push/mode/track/AddTrackMode.java",
"de/mossgrabers/controller/ableton/push/mode/device/DeviceBrowserMode.java",
"de/mossgrabers/controller/ableton/push/mode/SessionViewSelectMode.java",
"de/mossgrabers/controller/ableton/push/mode/ScalesMode.java",
"de/mossgrabers/controller/ableton/push/mode/FixedMode.java",
"de/mossgrabers/controller/ableton/push/mode/QuantizeMode.java",
"de/mossgrabers/controller/ableton/push/mode/AccentMode.java",
"de/mossgrabers/bitwig/controller/ableton/push/Push1ControllerExtensionDefinition.java",
"de/mossgrabers/bitwig/controller/ableton/push/Push2ControllerExtensionDefinition.java",
"de/mossgrabers/controller/ableton/push/controller/Push2Display.java",
"de/mossgrabers/bitwig/framework/daw/HostImpl.java",
"de/mossgrabers/controller/ableton/push/PushControllerDefinition.java",
"de/mossgrabers/controller/ableton/push/controller/PushUsbDisplay.java",
}
FORBIDDEN={"DeviceParamsMode.java","DeviceChainsMode.java","DeviceBrowserMode.java"}
def java_types(path):
 s=path.read_text(encoding="utf-8")
 p=re.search(r"^package\s+([\w.]+)\s*;",s,re.M)
 if not p: raise ValueError(f"Java package declaration missing: {path}")
 return {f"{p.group(1)}.{n}" for n in re.findall(r"^public\s+(?:(?:abstract|final|sealed)\s+)*(?:class|interface|enum|record)\s+(\w+)",s,re.M)}
def patch_targets(source):
 targets=set()
 current={}
 for line in source.splitlines():
  assignment=re.match(r'^\s*(\w+)\s*=\s*root\s*/\s*"src/main/java/([^"]+)"',line)
  if assignment:
   current[assignment.group(1)]=assignment.group(2)
  string_assignment=re.match(r'^\s*(\w+)\s*=\s*"src/main/java/([^"]+)"',line)
  if string_assignment:
   current[string_assignment.group(1)]=string_assignment.group(2)
  call=re.search(r"(?:replace_once|replace_menu_fragment|replace_java_method|remove_java_method)\s*\(\s*(\w+)",line)
  if call and call.group(1) in current:
   targets.add(current[call.group(1)])
  for name,path in current.items():
   if re.search(rf"\b{re.escape(name)}\.(?:write_text|unlink)\s*\(",line):
    targets.add(path)
  removed=re.search(r'root\s*/\s*"src/main/java/([^"]+)"\)\.unlink\s*\(',line)
  if removed:
   targets.add(removed.group(1))
 return targets
def validate_forbidden_navigation(source):
 forbidden=("selectPreviousInOutItem","selectNextInOutItem","hasPreviousInOutItem","hasNextInOutItem","navigateFilterColumn","canNavigateFilterColumn","findNavigableFilterColumn")
 return ["PUSHdriver-specific Device/Browser navigation state or methods remain."] if any(token in source for token in forbidden) else []


def validate_override_inventory(actual):
 errors=[f"Unreviewed project override: {p}" for p in sorted(actual-OVERRIDE_ALLOWLIST)]
 errors += [f"Override inventory entry is missing: {p}" for p in sorted(OVERRIDE_ALLOWLIST-actual)]
 for p in sorted(actual):
  if "/mode/" in f"/{p}": errors.append(f"Project-owned mode implementation is forbidden: {p}")
  if Path(p).name in FORBIDDEN: errors.append(f"Project-owned Device/Browser implementation is forbidden: {p}")
 return errors
def duplicate_setting_ids(source):
 entries=re.findall(r'get(?:Boolean|Enum|Integer|Range|Color|Signal|String|Number)Setting\s*\(\s*"([^"]*)"\s*,\s*(CATEGORY_[A-Z0-9_]+)',source)
 counts={}
 for name,category in entries:
  key=(category,name)
  counts[key]=counts.get(key,0)+1
 return sorted(f"{category}::{name}" for (category,name),count in counts.items() if count>1)


def duplicate_button_ids(source):
 entries=re.findall(r'\b(PUSH_BUTTON_[A-Z0-9_]+)\s*=\s*(0x[0-9a-fA-F]+|\d+)\s*;',source)
 counts={}
 for name,value in entries:
  number=int(value,0)
  counts.setdefault(number,[]).append(name)
 return sorted(", ".join(names) for names in counts.values() if len(names)>1)


def mask_java_comments_and_literals(source):
 """Blank Java comments and literals while preserving offsets and newlines."""
 chars = list(source)
 state = "code"
 index = 0
 while index < len(source):
  char = source[index]
  following = source[index + 1] if index + 1 < len(source) else ""
  if state == "code":
   if source.startswith('"""', index):
    for offset in range(3): chars[index + offset] = " "
    index += 3
    state = "text_block"
    continue
   if char == "/" and following == "/":
    chars[index] = chars[index + 1] = " "
    index += 2
    state = "line_comment"
    continue
   if char == "/" and following == "*":
    chars[index] = chars[index + 1] = " "
    index += 2
    state = "block_comment"
    continue
   if char == '"':
    chars[index] = " "
    index += 1
    state = "string"
    continue
   if char == "'":
    chars[index] = " "
    index += 1
    state = "character"
    continue
  elif state == "line_comment":
   if char == "\n":
    state = "code"
   else:
    chars[index] = " "
  elif state == "block_comment":
   if char == "*" and following == "/":
    chars[index] = chars[index + 1] = " "
    index += 2
    state = "code"
    continue
   if char != "\n":
    chars[index] = " "
  elif state in ("string", "character"):
   if char == "\\":
    chars[index] = " "
    if index + 1 < len(source) and source[index + 1] != "\n":
     chars[index + 1] = " "
    index += 2
    continue
   if (state == "string" and char == '"') or (state == "character" and char == "'"):
    chars[index] = " "
    state = "code"
   elif char != "\n":
    chars[index] = " "
  elif state == "text_block":
   if source.startswith('"""', index):
    for offset in range(3): chars[index + offset] = " "
    index += 3
    state = "code"
    continue
   if char != "\n":
    chars[index] = " "
  index += 1
 return "".join(chars)


def method_inventory(source):
 """Return declared method names, ignoring comments and Java literal contents."""
 code = mask_java_comments_and_literals(source)
 return sorted(re.findall(r"\b(?:public|protected|private)\s+(?:(?:static|final|abstract|synchronized|native)\s+)*[\w<>, ?\[\].]+\s+(\w+)\s*\(", code))


def validate_mode_method_inventory(project_source, upstream_source, path):
 project_methods=method_inventory(project_source)
 upstream_methods=method_inventory(upstream_source)
 if project_methods==upstream_methods:
  return []
 return [f"Device mode method inventory differs from upstream in {path}: added={sorted(set(project_methods)-set(upstream_methods))}, removed={sorted(set(upstream_methods)-set(project_methods))}"]

def api_method_inventory(source):
 """Return externally callable method names exposed by a Java type."""
 code = mask_java_comments_and_literals(source)
 if re.search(r"\binterface\b", code):
  # Interface methods are implicitly public and commonly omit the modifier.
  return sorted(re.findall(
   r"(?m)^\s*(?:[\w<>, ?\[\].]+)\s+(\w+)\s*\([^;{}]*\)\s*;",
   code,
  ))
 return sorted(re.findall(
  r"\b(?:public|protected)\s+(?:(?:static|final|abstract|synchronized|native)\s+)*"
  r"[\w<>, ?\[\].]+\s+(\w+)\s*\(",
  code,
 ))


def validate_override_api_surface(project_source, upstream_source, path):
 """Ensure a project-owned replacement does not silently drop upstream API methods."""
 project_methods = set(api_method_inventory(project_source))
 upstream_methods = set(api_method_inventory(upstream_source))
 missing = sorted(upstream_methods - project_methods)
 if missing:
  return [f"Override drops upstream public/protected methods in {path}: {missing}"]
 return []


def validate_device_chains_guard(source):
 errors=[]
 if "if (index < 0 || index >= slotChains.length)" not in source:
  errors.append("Device Chains selection must reject negative and out-of-range ROW1 indices.")
 if not re.search(r"return\s+index\s*>=\s*0\s*&&\s*index\s*<\s*slotChains\.length\s*\?\s*existsColor\s*:\s*offColor\s*;", source):
  observed=[line.strip() for line in source.splitlines() if "slotChains.length" in line or "existsColor" in line]
  errors.append(f"Device Chains LED guard missing; observed selector lines: {observed}")
 return errors

def validate_poly_note_observer_routing(source):
 code = mask_java_comments_and_literals(source)
 errors=[]
 registrations = re.findall(r"\baddNoteObserver\s*\(", code)
 if len(registrations) != 1:
  errors.append(f"Poly Sequencer must register exactly one persistent note observer; found {len(registrations)}.")
 guarded = re.search(
  r"tb\.addNoteObserver\s*\(\s*\(trackIndex,\s*note,\s*velocity\)\s*->\s*\{\s*"
  r"if\s*\(this\.surface\.getViewManager\s*\(\)\.getActive\s*\(\)\s*==\s*this\)\s*"
  r"this\.keyManager\.call\s*\(trackIndex,\s*note,\s*velocity\)\s*;\s*\}\s*\)\s*;",
  code,
 )
 if not guarded:
  errors.append("Poly note observer must route note feedback only to the currently active view.")
 return errors


def validate_in_out_contract(setup, left, right, control, virtual, hardware, runtime):
 errors=[]
 checks=[
  (re.search(r"PUSH_BUTTON_DEVICE_LEFT\s*=\s*62",control) is not None,"Physical left/CC62 must be In."),
  (re.search(r"PUSH_BUTTON_DEVICE_RIGHT\s*=\s*63",control) is not None,"Physical right/CC63 must be Out."),
  ('this.addButton (ButtonID.PAGE_LEFT, "In"' in setup,"CC62/Page Left label must be In."),
  ('this.addButton (ButtonID.PAGE_RIGHT, "Out"' in setup,"CC63/Page Right label must be Out."),
  ("deviceParamsMode.selectNextItem ()" in left and "deviceParamsMode.selectNextItemPage ()" in left and "activeMode.selectNextItemPage ()" in left,"In command must delegate to upstream next-item/page methods."),
  ("deviceParamsMode.selectPreviousItem ()" in right and "deviceParamsMode.selectPreviousItemPage ()" in right and "activeMode.selectPreviousItemPage ()" in right,"Out command must delegate to upstream previous-item/page methods."),
  ("public static final int IN = 62;" in virtual and "public static final int OUT = 63;" in virtual,"Virtual Push button IDs must match hardware CC62/CC63."),
  ("In (CC 62) selects the next device" in hardware and "Out (CC 63) selects the previous" in hardware,"Hardware documentation must define the In/Out direction."),
  ('requireAction ("device.selectNextItem", "In (CC 62)' in runtime and 'requireAction ("device.selectPreviousItem", "Out (CC 63)' in runtime,"Runtime test must verify each physical button independently."),
  ('parameterBank.selectNextPage' in runtime and 'parameterBank.selectPreviousPage' in runtime and 'selectedColumnIndex () == inOutColumnBefore + 1' in runtime and 'selectedColumnIndex () == inOutColumnBefore' in runtime and 'contentTypeIndex () == inOutContentBefore' in runtime,"Runtime test must verify parameter-page and Browser column direction independently."),
 ]
 for ok,message in checks:
  if not ok: errors.append(message)
 return errors


CONTROLLER_SOURCE_AREAS = ("command", "mode", "view")
# The Push 1 assembly deliberately replaces the upstream split Drum 4/8 views
# with the shared Push 1 DrumView implementation. Keep these removals explicit.
INTENTIONAL_UPSTREAM_EXCLUSIONS = {
    "view/Drum4View.java",
    "view/Drum8View.java",
}


def validate_upstream_controller_inventory(upstream_root, assembled_root):
    """Ensure assembly retains every upstream Push command, mode and view source."""
    errors = []
    upstream_package = Path(upstream_root) / "src/main/java/de/mossgrabers/controller/ableton/push"
    assembled_package = Path(assembled_root) / "de/mossgrabers/controller/ableton/push"
    if not upstream_package.is_dir():
        return [f"Pinned upstream Push source directory is missing: {upstream_package}"]
    if not assembled_package.is_dir():
        return [f"Assembled Push source directory is missing: {assembled_package}"]

    for area in CONTROLLER_SOURCE_AREAS:
        source_dir = upstream_package / area
        target_dir = assembled_package / area
        if not source_dir.is_dir():
            errors.append(f"Pinned upstream controller {area} directory is missing.")
            continue
        upstream_files = {
            path.relative_to(source_dir).as_posix()
            for path in source_dir.rglob("*.java")
        }
        exclusions = {
            item.removeprefix(area + "/")
            for item in INTENTIONAL_UPSTREAM_EXCLUSIONS
            if item.startswith(area + "/")
        }
        expected_files = upstream_files - exclusions
        assembled_files = (
            {path.relative_to(target_dir).as_posix() for path in target_dir.rglob("*.java")}
            if target_dir.is_dir() else set()
        )
        missing = sorted(expected_files - assembled_files)
        if missing:
            errors.append(
                f"Upstream Push {area} source omitted by assembly: {missing}"
            )
    return errors



def validate_upstream_controller_method_inventory(upstream_root, assembled_root):
    """Reject unreviewed method-surface drift in retained upstream Push sources."""
    errors = []
    upstream_package = Path(upstream_root) / "src/main/java/de/mossgrabers/controller/ableton/push"
    assembled_package = Path(assembled_root) / "de/mossgrabers/controller/ableton/push"
    if not upstream_package.is_dir() or not assembled_package.is_dir():
        return errors

    for area in CONTROLLER_SOURCE_AREAS:
        source_dir = upstream_package / area
        target_dir = assembled_package / area
        if not source_dir.is_dir() or not target_dir.is_dir():
            continue
        for upstream_file in sorted(source_dir.rglob("*.java")):
            relative = upstream_file.relative_to(upstream_package).as_posix()
            if relative in INTENTIONAL_UPSTREAM_EXCLUSIONS:
                continue
            allowlist_path = f"de/mossgrabers/controller/ableton/push/{relative}"
            if allowlist_path in PATCH_TARGET_ALLOWLIST or allowlist_path in OVERRIDE_ALLOWLIST:
                continue
            assembled_file = target_dir / upstream_file.relative_to(source_dir)
            if not assembled_file.is_file():
                continue  # The source inventory check reports omissions.
            try:
                upstream_methods = method_inventory(upstream_file.read_text(encoding="utf-8"))
                assembled_methods = method_inventory(assembled_file.read_text(encoding="utf-8"))
            except OSError as error:
                errors.append(f"Cannot inspect upstream controller source {relative}: {error}")
                continue
            if upstream_methods != assembled_methods:
                added = sorted(set(assembled_methods) - set(upstream_methods))
                removed = sorted(set(upstream_methods) - set(assembled_methods))
                errors.append(
                    f"Unreviewed upstream Push method-surface drift in {relative}: "
                    f"added={added}, removed={removed}"
                )
    return errors


def validate_unique_types(files):
 owners={}; errors=[]
 for path in files:
  try: names=java_types(path)
  except ValueError as e: errors.append(str(e)); continue
  for name in names:
   if name in owners: errors.append(f"Duplicate Java type {name}: {owners[name]} and {path}")
   else: owners[name]=path
 return errors
def main():
 errors=[]
 errors += verify_vendor(UPSTREAM)
 root=ROOT/"overrides/java"
 actual_overrides={p.relative_to(root).as_posix() for p in root.rglob("*.java")} if root.exists() else set()
 errors += validate_override_inventory(actual_overrides)
 for rel in sorted(actual_overrides):
  own=root/rel; upstream=UPSTREAM/"src/main/java"/rel
  try:
   own_source = own.read_text(encoding="utf-8")
   errors += validate_forbidden_navigation(own_source)
   if upstream.is_file():
    upstream_source = upstream.read_text(encoding="utf-8")
    if java_types(own)!=java_types(upstream):
     errors.append(f"Override changes upstream type identity: {rel}")
    errors += validate_override_api_surface(own_source, upstream_source, rel)
  except ValueError as e: errors.append(str(e))
 prepare=(ROOT/"scripts/prepare_push1.py").read_text(encoding="utf-8")
 drum_patches=(ROOT/"scripts/push1_drum_track_state.py").read_text(encoding="utf-8")
 targets=patch_targets(prepare+"\n"+drum_patches)
 if targets!=PATCH_TARGET_ALLOWLIST:
  errors.append(f"Upstream patch inventory changed. Unreviewed={sorted(targets-PATCH_TARGET_ALLOWLIST)}; stale={sorted(PATCH_TARGET_ALLOWLIST-targets)}")
 errors += validate_forbidden_navigation(prepare)
 if not ASSEMBLED.exists(): errors.append("Assembled Java tree missing; run scripts/prepare_push1.py first.")
 else:
  errors += validate_unique_types(list(ASSEMBLED.rglob("*.java")))
  errors += validate_upstream_controller_inventory(UPSTREAM, ASSEMBLED)
  errors += validate_upstream_controller_method_inventory(UPSTREAM, ASSEMBLED)
  poly_observer_file=ASSEMBLED/"de/mossgrabers/framework/view/sequencer/AbstractPolySequencerView.java"
  if poly_observer_file.is_file():
   errors += validate_poly_note_observer_routing(poly_observer_file.read_text(encoding="utf-8"))
  else:
   errors.append("Assembled AbstractPolySequencerView missing; active-view observer routing cannot be verified.")
  chains_file=ASSEMBLED/"de/mossgrabers/controller/ableton/push/mode/device/DeviceChainsMode.java"
  if chains_file.is_file():
   errors += validate_device_chains_guard(chains_file.read_text(encoding="utf-8"))
  setup_file=ASSEMBLED/"de/mossgrabers/controller/ableton/push/PushControllerSetup.java"
  left_file=ASSEMBLED/"de/mossgrabers/controller/ableton/push/command/trigger/PageLeftCommand.java"
  right_file=ASSEMBLED/"de/mossgrabers/controller/ableton/push/command/trigger/PageRightCommand.java"
  control_file=ASSEMBLED/"de/mossgrabers/controller/ableton/push/controller/PushControlSurface.java"
  if all(p.is_file() for p in (setup_file,left_file,right_file,control_file)):
   virtual_file=ROOT/"tests/java/VirtualPush1Device.java"
   hardware_file=ROOT/"docs/PUSH1-HARDWARE.md"
   runtime_file=ROOT/"tests/java/VirtualPush1RuntimeTest.java"
   errors += validate_in_out_contract(
    setup_file.read_text(encoding="utf-8"),left_file.read_text(encoding="utf-8"),
    right_file.read_text(encoding="utf-8"),control_file.read_text(encoding="utf-8"),
    virtual_file.read_text(encoding="utf-8"),hardware_file.read_text(encoding="utf-8"),
    runtime_file.read_text(encoding="utf-8"))
  config_file=ASSEMBLED/"de/mossgrabers/controller/ableton/push/PushConfiguration.java"
  surface_file=ASSEMBLED/"de/mossgrabers/controller/ableton/push/controller/PushControlSurface.java"
  if config_file.is_file():
   config_source=config_file.read_text(encoding="utf-8")
   duplicate_settings=duplicate_setting_ids(config_source)
   if duplicate_settings: errors.append(f"Duplicate settings identifiers: {duplicate_settings}")
   if not re.search(r"if\s*\(this\.isPush2\)\s*this\.activatePush2PadSettings\s*\(globalSettings\)\s*;\s*else\s*this\.activatePush1PadSettings\s*\(globalSettings\)\s*;",config_source):
    errors.append("Push 1 and Push 2 pad settings are no longer mutually exclusive.")
  if surface_file.is_file():
   duplicate_buttons=duplicate_button_ids(surface_file.read_text(encoding="utf-8"))
   if duplicate_buttons: errors.append(f"Duplicate Push button MIDI identifiers: {duplicate_buttons}")
  built=ASSEMBLED/"de/mossgrabers/controller/ableton/push/mode/device"
  upstream=UPSTREAM/"src/main/java/de/mossgrabers/controller/ableton/push/mode/device"
  if built.exists() and upstream.exists():
   expected={p.name for p in upstream.glob("*.java")}; actual={p.name for p in built.glob("*.java")}
   if actual!=expected: errors.append(f"Device class inventory differs from upstream: extra={sorted(actual-expected)}, missing={sorted(expected-actual)}")
   for name in sorted(actual & expected):
    project_file=built/name; upstream_file=upstream/name
    errors += validate_mode_method_inventory(project_file.read_text(encoding="utf-8"),upstream_file.read_text(encoding="utf-8"),name)
 if errors:
  for e in errors: print("SOURCE OWNERSHIP ERROR: "+e,file=sys.stderr)
  return 1
 print("Source ownership passed: no project Device-mode implementation; overrides and patches inventoried; assembled public Java types unique.")
 return 0
if __name__=="__main__": raise SystemExit(main())
