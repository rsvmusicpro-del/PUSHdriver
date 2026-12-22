#!/usr/bin/env python3
"""Assemble the DrivenByMoss 19.2.2 sources required by the Push 1 extension."""
from pathlib import Path
import shutil
from push1_drum_track_state import apply as apply_drum_track_state

root = Path.cwd()
from vendor_drivenbymoss import verify_vendor

upstream = root / "vendor/DrivenByMoss"
vendor_errors = verify_vendor(upstream)
if vendor_errors:
    raise SystemExit("\n".join(vendor_errors))

# Rebuild generated inputs from a clean state so repeated local builds cannot
# retain Java sources, service registrations or Maven artifacts from old runs.
shutil.rmtree(root / "src/main/java/de/mossgrabers", ignore_errors=True)
shutil.rmtree(root / "src/main/resources/META-INF/services", ignore_errors=True)
shutil.rmtree(root / "src/assembly", ignore_errors=True)
shutil.rmtree(root / "src/main/resources/devices", ignore_errors=True)
shutil.rmtree(root / "src/main/resources/images", ignore_errors=True)
(root / "src/main/resources/DrivenByMoss-Manual.pdf").unlink(missing_ok=True)
(root / "DrivenByMoss-Manual.pdf").unlink(missing_ok=True)
shutil.rmtree(root / "maven-local-repository", ignore_errors=True)
java = root / "src/main/java/de/mossgrabers"
resources = root / "src/main/resources/META-INF/services"
java.mkdir(parents=True, exist_ok=True)
resources.mkdir(parents=True, exist_ok=True)

# Preserve the upstream LGPL-3.0 and GPL-3.0 license texts in every packaged
# extension, with an explicit notice identifying the incorporated framework.
meta_inf = root / "src/main/resources/META-INF"
meta_inf.mkdir(parents=True, exist_ok=True)
shutil.copy2(upstream / "LICENSE", meta_inf / "LICENSE")
shutil.copy2(root / "licenses/GPL-3.0.txt", meta_inf / "GPL-3.0.txt")
(meta_inf / "NOTICE").write_text(
    "PUSHdriver contains code derived from DrivenByMoss 19.2.2 by Jürgen Moßgraber.\n"
    "The derived framework is licensed under GNU LGPL version 3.0.\n"
    "See META-INF/LICENSE and META-INF/GPL-3.0.txt in this extension.\n"
    "Corresponding source and project modifications: https://github.com/rsvmusicpro-del/PUSHdriver\n",
    encoding="utf-8",
)

def copy_tree(source: str, destination: str) -> None:
    shutil.copytree(upstream / source, root / destination, dirs_exist_ok=True)

# Copy runtime data used by HostImpl and the controller UI. In particular,
# HostImpl.readDeviceFiles() wraps these streams without a null check, so omitting
# devices/*.txt makes extension construction fail before init() is reached.
for resource_dir in ("devices", "images"):
    copy_tree(f"src/main/resources/{resource_dir}", f"src/main/resources/{resource_dir}")
# Keep the human-readable manual in the distribution bundle, not inside
# the installable runtime JAR. The assembly descriptor already includes this
# root-level file; CI also publishes it as a separate documentation artifact.
shutil.copy2(
    upstream / "src/main/resources/Documentation/DrivenByMoss-Manual.pdf",
    root / "DrivenByMoss-Manual.pdf",
)

def replace_once(path: Path, old: str, new: str, label: str) -> None:
    content = path.read_text()
    # Skip only when the requested replacement is already present, without
    # confusing generic lines (for example, an existing null slot) elsewhere.
    if new and new in content and (old in new or old not in content):
        return
    if content.count(old) != 1:
        raise SystemExit(f"{label}: expected exactly one source match")
    path.write_text(content.replace(old, new, 1))


def replace_java_method(path: Path, signature: str, replacement: str, label: str) -> None:
    source = path.read_text()
    start = source.find(signature)
    if start < 0:
        raise SystemExit(f"{label}: method signature not found")
    brace = source.find("{", start)
    if brace < 0:
        raise SystemExit(f"{label}: method body not found")
    depth = 0
    end = None
    for position in range(brace, len(source)):
        if source[position] == "{":
            depth += 1
        elif source[position] == "}":
            depth -= 1
            if depth == 0:
                end = position + 1
                break
    if end is None:
        raise SystemExit(f"{label}: unclosed method body")
    path.write_text(source[:start] + replacement + source[end:])


def remove_java_method(path: Path, signature: str, label: str) -> None:
    """Remove a Java method/declaration and its adjacent Javadoc/Override annotation."""
    source = path.read_text()
    signature_start = source.find(signature)
    if signature_start < 0:
        raise SystemExit(f"{label}: method signature not found")

    start = signature_start
    doc_start = source.rfind("/**", 0, signature_start)
    doc_end = source.rfind("*/", 0, signature_start)
    if doc_start >= 0 and doc_end >= doc_start:
        between = source[doc_end + 2:signature_start].strip()
        if between in ("", "@Override"):
            start = doc_start
    else:
        annotation_start = source.rfind("@Override", 0, signature_start)
        if annotation_start >= 0 and source[annotation_start:signature_start].strip() == "@Override":
            start = annotation_start

    opening = source.find("{", signature_start)
    semicolon = source.find(";", signature_start)
    if semicolon >= 0 and (opening < 0 or semicolon < opening):
        end = semicolon + 1
    else:
        if opening < 0:
            raise SystemExit(f"{label}: method body/declaration not found")
        depth = 0
        end = None
        for position in range(opening, len(source)):
            if source[position] == "{":
                depth += 1
            elif source[position] == "}":
                depth -= 1
                if depth == 0:
                    end = position + 1
                    break
        if end is None:
            raise SystemExit(f"{label}: unclosed method body")
    path.write_text(source[:start] + source[end:])

copy_tree("src/main/java/de/mossgrabers/framework", "src/main/java/de/mossgrabers/framework")
copy_tree("src/main/java/de/mossgrabers/bitwig/framework", "src/main/java/de/mossgrabers/bitwig/framework")

# Compose each LCD row with one builder instead of repeated immutable String
# concatenation. The appended cell sequence and null-string semantics are
# identical; only intermediate allocations are removed.
text_display = root / "src/main/java/de/mossgrabers/framework/controller/display/AbstractTextDisplay.java"
replace_java_method(text_display, "    public ITextDisplay done (final int row)",
    """    public ITextDisplay done (final int row)
    {
        if (this.fullRows[row] != null)
        {
            this.message[row] = this.fullRows[row];
            this.fullRows[row] = null;
        }
        else
        {
            final int index = row * this.noOfCells;
            final StringBuilder rowText = new StringBuilder (this.noOfCharacters);
            for (int i = 0; i < this.noOfCells; i++)
                rowText.append (this.cells[index + i]);
            this.message[row] = rowText.toString ();
        }

        return this;
    }""", "Push 1 LCD row composition allocation reduction")

# Strip the unused expressive-MIDI feature from the Push 1 build output only.
# The pinned upstream vendor tree remains unchanged for provenance and updates.
midi_output_base = root / "src/main/java/de/mossgrabers/framework/daw/midi/AbstractMidiOutput.java"
midi_output_interface = root / "src/main/java/de/mossgrabers/framework/daw/midi/IMidiOutput.java"
note_input_base = root / "src/main/java/de/mossgrabers/framework/daw/midi/AbstractNoteInput.java"
note_input_interface = root / "src/main/java/de/mossgrabers/framework/daw/midi/INoteInput.java"
note_input_impl = root / "src/main/java/de/mossgrabers/bitwig/framework/midi/NoteInputImpl.java"

remove_java_method(midi_output_interface, "    void configureMPE (int zone, int numberOfChannels)", "Push 1 output interface cleanup")
remove_java_method(midi_output_interface, "    void sendMPEPitchbendRange (int zone, int range)", "Push 1 output interface cleanup")
remove_java_method(midi_output_base, "    public void configureMPE (final int zone, final int numberOfChannels)", "Push 1 output implementation cleanup")
remove_java_method(midi_output_base, "    public void sendMPEPitchbendRange (final int zone, final int range)", "Push 1 output implementation cleanup")
remove_java_method(note_input_interface, "    void enableMPE (boolean enable)", "Push 1 note-input interface cleanup")
remove_java_method(note_input_interface, "    void setMPEPitchBendSensitivity (int pitchBendRange)", "Push 1 note-input interface cleanup")
remove_java_method(note_input_impl, "    public void enableMPE (final boolean enable)", "Push 1 Bitwig note-input cleanup")
remove_java_method(note_input_impl, "    public void setMPEPitchBendSensitivity (final int pitchBendRange)", "Push 1 Bitwig note-input cleanup")

replace_once(midi_output_base,
    "    /** The MIDI status byte for MPE Zone 1. */\n"
    "    public static final int    ZONE_1                                  = 0xB0;\n"
    "    /** The MIDI status byte for MPE Zone 2. */\n"
    "    public static final int    ZONE_2                                  = 0xBF;\n\n"
    "    protected static final int REGISTERED_PARAMETER_NUMBER_MSB         = 0x65;\n"
    "    protected static final int REGISTERED_PARAMETER_NUMBER_LSB         = 0x64;\n"
    "    protected static final int DATA_ENTRY_MPE                          = 0x06;\n"
    "    protected static final int PARAMETER_MPE_CONFIG_MSB                = 0x00;\n"
    "    protected static final int PARAMETER_MPE_CONFIG_LSB                = 0x06;\n"
    "    protected static final int PARAMETER_MPE_PITCHBEND_SENSITIVITY_MSB = 0x00;\n"
    "    protected static final int PARAMETER_MPE_PITCHBEND_SENSITIVITY_LSB = 0x00;\n",
    "", "Push 1 unused expressive-MIDI constants cleanup")
replace_once(note_input_base,
    "    protected boolean     isMPEEnabled            = false;\n"
    "    protected int         mpePitchBendSensitivity = 48;\n",
    "", "Push 1 unused expressive-MIDI state cleanup")

# Validate every short-message and SysEx frame at the final Push 1 MIDI output
# adapter. The pinned upstream vendor snapshot remains byte-for-byte unchanged.
midi_output = root / "src/main/java/de/mossgrabers/bitwig/framework/midi/MidiOutputImpl.java"
replace_java_method(midi_output, "    public void sendSysex (final byte [] data)",
    """    public void sendSysex (final byte [] data)
    {
        de.mossgrabers.framework.daw.midi.Push1MidiMessage.validateSysEx (data);
        this.port.sendSysex (data.clone ());
    }""", "Push 1 byte-array SysEx output validation")
replace_java_method(midi_output, "    public void sendSysex (final String data)",
    """    public void sendSysex (final String data)
    {
        de.mossgrabers.framework.daw.midi.Push1MidiMessage.validateSysEx (data);
        this.port.sendSysex (data);
    }""", "Push 1 string SysEx output validation")
replace_java_method(midi_output, "    protected void sendMidiShort",
    """    protected void sendMidiShort (final int status, final int data1, final int data2)
    {
        de.mossgrabers.framework.daw.midi.Push1MidiMessage.validateShortMessage (status, data1, data2);
        this.port.sendMidi (status, data1, data2);
    }""", "Push 1 short MIDI output validation")

# Push 1 uses MIDI only; the Bitwig USB-HID adapter exists for other hardware.
shutil.rmtree(root / "src/main/java/de/mossgrabers/bitwig/framework/usb", ignore_errors=True)
copy_tree("src/main/java/de/mossgrabers/bitwig/controller/ableton/push",
          "src/main/java/de/mossgrabers/bitwig/controller/ableton/push")
copy_tree("src/main/java/de/mossgrabers/controller/ableton/push",
          "src/main/java/de/mossgrabers/controller/ableton/push")

# Push 1 Ribbon menu: physical rows follow the corresponding LCD halves.
# Push 2 keeps the upstream interaction and LED palette unchanged.
ribbon = root / "src/main/java/de/mossgrabers/controller/ableton/push/mode/RibbonMode.java"
replace_java_method(ribbon, "    public void onFirstRow (final int index, final ButtonEvent event)",
    """    public void onFirstRow (final int index, final ButtonEvent event)
    {
        if (event != ButtonEvent.UP)
            return;
        if (this.isPush2)
        {
            if (index < RibbonMode.FUNCTION_IDS.length)
                this.configuration.setRibbonMode (index);
            else
                this.surface.getModeManager ().restore ();
            return;
        }
        // Push 1 ROW1 is physically aligned with the upper LCD choices.
        if (index == 0)
            return;
        if (index < 5)
            this.configuration.setRibbonModeCC (RibbonMode.MIDI_CCS[index - 1]);
        else if (index < 8)
            this.configuration.setRibbonNoteRepeat (index - 5);
    }""", "Push 1 Ribbon upper-row selection")
replace_java_method(ribbon, "    public void onSecondRow (final int index, final ButtonEvent event)",
    """    public void onSecondRow (final int index, final ButtonEvent event)
    {
        if (event != ButtonEvent.UP)
            return;
        if (this.isPush2)
        {
            if (index == 0)
                return;
            if (index < 5)
                this.surface.getConfiguration ().setRibbonModeCC (RibbonMode.MIDI_CCS[index - 1]);
            else
                this.configuration.setRibbonNoteRepeat (index - 5);
            return;
        }
        // Push 1 ROW2 is physically aligned with the lower LCD Function choices.
        if (index < RibbonMode.FUNCTION_IDS.length)
            this.configuration.setRibbonMode (index);
        else
            this.surface.getModeManager ().restore ();
    }""", "Push 1 Ribbon lower-row selection")
replace_java_method(ribbon, "    public String getButtonColorID (final ButtonID buttonID)",
    """    public String getButtonColorID (final ButtonID buttonID)
    {
        if (!this.isPush2)
        {
            int index = this.isButtonRow (0, buttonID);
            if (index >= 0)
            {
                if (index == 0)
                    return AbstractFeatureGroup.BUTTON_COLOR_OFF;
                if (index < 5)
                    return this.configuration.getRibbonModeCCVal () == RibbonMode.MIDI_CCS[index - 1]
                        ? de.mossgrabers.controller.ableton.push.controller.PushColorManager.PUSH_ORANGE_HI
                        : de.mossgrabers.controller.ableton.push.controller.PushColorManager.PUSH_ORANGE_LO;
                return this.configuration.getRibbonNoteRepeat () == index - 5
                    ? de.mossgrabers.controller.ableton.push.controller.PushColorManager.PUSH_RED_HI
                    : de.mossgrabers.controller.ableton.push.controller.PushColorManager.PUSH_RED_LO;
            }

            index = this.isButtonRow (1, buttonID);
            if (index >= 0)
            {
                if (index >= RibbonMode.FUNCTION_IDS.length)
                    return AbstractFeatureGroup.BUTTON_COLOR_OFF;
                return this.configuration.getRibbonMode () == RibbonMode.FUNCTION_IDS[index]
                    ? de.mossgrabers.controller.ableton.push.controller.PushColorManager.PUSH_WHITE_2
                    : de.mossgrabers.controller.ableton.push.controller.PushColorManager.PUSH_GREEN_2;
            }
            return AbstractFeatureGroup.BUTTON_COLOR_OFF;
        }

        int index = this.isButtonRow (0, buttonID);
        if (index >= 0)
        {
            if (index < RibbonMode.FUNCTION_IDS.length)
                return this.configuration.getRibbonMode () == PushConfiguration.RIBBON_MODE_PITCH + index ? AbstractMode.BUTTON_COLOR_HI : AbstractFeatureGroup.BUTTON_COLOR_ON;
            return AbstractFeatureGroup.BUTTON_COLOR_OFF;
        }

        index = this.isButtonRow (1, buttonID);
        if (index >= 0)
        {
            if (index == 0)
                return AbstractFeatureGroup.BUTTON_COLOR_OFF;
            if (index < 5)
                return this.isPush2 ? AbstractFeatureGroup.BUTTON_COLOR_ON : AbstractMode.BUTTON_COLOR2_ON;
            return this.configuration.getRibbonNoteRepeat () == index - 5 ? AbstractMode.BUTTON_COLOR_HI : AbstractFeatureGroup.BUTTON_COLOR_ON;
        }

        return AbstractFeatureGroup.BUTTON_COLOR_OFF;
    }""", "Push 1 Ribbon row-aligned LED feedback")

# Guard all inherited Push drum grid entry points before translating MIDI notes
# into matrix coordinates. The physical Push 1 pad protocol is exactly 36..99.
def guard_physical_pad_grid(path: Path, label: str, note_parameter: str = "note") -> None:
    source = path.read_text()
    signature = f"    public void onGridNote (final int {note_parameter}, final int velocity)"
    start = source.find(signature)
    if start < 0:
        raise SystemExit(f"{label}: onGridNote method not found")
    brace = source.find("{", start)
    if brace < 0:
        raise SystemExit(f"{label}: onGridNote body not found")
    guard = f"if ({note_parameter} < 36 || {note_parameter} > 99 || velocity < 0 || velocity > 127)"
    if guard in source[brace:brace + 400]:
        return
    source = source[:brace + 1] + "\n        " + guard + "\n            return;\n" + source[brace + 1:]
    path.write_text(source)


guard_physical_pad_grid(
    root / "src/main/java/de/mossgrabers/framework/view/AbstractPlayView.java",
    "Push 1 play/piano pad bounds", "key")
guard_physical_pad_grid(
    root / "src/main/java/de/mossgrabers/framework/view/AbstractChordView.java",
    "Push 1 chord pad bounds", "key")
guard_physical_pad_grid(
    root / "src/main/java/de/mossgrabers/controller/ableton/push/view/PrgChangeView.java",
    "Push 1 Program Change pad bounds")

# Apply the 19.2.2 Push 1 firmware inquiry parser and LCD row-width fixes.
device_inquiry = root / "src/main/java/de/mossgrabers/framework/daw/midi/DeviceInquiry.java"
replace_once(device_inquiry,
    "    public int [] getData ()\n"
    "    {\n"
    "        return this.data;\n"
    "    }",
    "    public int [] getData ()\n"
    "    {\n"
    "        return this.data.clone ();\n"
    "    }",
    "DeviceInquiry defensive response accessor")

# The parsed SysEx packet must not retain a caller-owned mutable array.
replace_once(device_inquiry,
    "        this.data = data;\n",
    "        this.data = data == null ? new int [0] : data.clone ();\n"
    "        if (data == null)\n"
    "        {\n"
    "            this.responseType = ResponseType.ERROR;\n"
    "            return;\n"
    "        }\n",
    "DeviceInquiry null-safe defensive copy")

# Reject malformed MIDI SysEx data bytes before parsing device identity fields.
replace_once(device_inquiry,
    "        if (data[0] != 0xF0 || data[1] != 0x7E || data[3] != 0x06 || data[4] != 0x02 || data[data.length - 1] != 0xF7)\n"
    "            this.responseType = ResponseType.ERROR;\n",
    "        if (data[0] != 0xF0 || data[1] != 0x7E || data[3] != 0x06 || data[4] != 0x02 || data[data.length - 1] != 0xF7)\n"
    "            this.responseType = ResponseType.ERROR;\n"
    "        if (this.responseType != ResponseType.ERROR)\n"
    "        {\n"
    "            for (int i = 1; i < this.data.length - 1; i++)\n"
    "            {\n"
    "                if (this.data[i] < 0 || this.data[i] > 0x7F)\n"
    "                {\n"
    "                    this.responseType = ResponseType.ERROR;\n"
    "                    break;\n"
    "                }\n"
    "            }\n"
    "        }\n"
    "        // MIDI manufacturer IDs are one byte unless the first byte is zero,\n"
    "        // in which case two additional manufacturer bytes follow. Exact\n"
    "        // standard packet lengths must agree with that encoding.\n"
    "        if (this.responseType == ResponseType.SHORT && this.data[OFFSET_MANUFACTURER_ID] == 0\n"
    "            || this.responseType == ResponseType.LONG && this.data[OFFSET_MANUFACTURER_ID] != 0)\n"
    "            this.responseType = ResponseType.ERROR;\n",
    "DeviceInquiry seven-bit SysEx validation")


# Manufacturer-ID width is determined by its leading byte, not by the
# overall length of a non-standard extended identity reply.
replace_once(device_inquiry,
    "        // Old 1 byte ID\n"
    "        if (this.responseType == ResponseType.SHORT)\n"
    "        {\n"
    "            return new int []\n"
    "            {\n"
    "                this.data[OFFSET_MANUFACTURER_ID]\n"
    "            };\n"
    "        }\n\n"
    "        // Newer 3-byte ID if first byte is 0\n"
    "        return new int []\n"
    "        {\n"
    "            this.data[OFFSET_MANUFACTURER_ID],\n"
    "            this.data[OFFSET_MANUFACTURER_ID + 1],\n"
    "            this.data[OFFSET_MANUFACTURER_ID + 2]\n"
    "        };",
    "        // MIDI reserves a leading zero for the three-byte manufacturer form.\n"
    "        if (this.data[OFFSET_MANUFACTURER_ID] != 0)\n"
    "            return new int [] { this.data[OFFSET_MANUFACTURER_ID] };\n"
    "        return new int []\n"
    "        {\n"
    "            this.data[OFFSET_MANUFACTURER_ID],\n"
    "            this.data[OFFSET_MANUFACTURER_ID + 1],\n"
    "            this.data[OFFSET_MANUFACTURER_ID + 2]\n"
    "        };",
    "DeviceInquiry manufacturer ID width")
replace_once(device_inquiry,
    "        return this.responseType == ResponseType.SHORT ? OFFSET_CONTENT_SHORT : OFFSET_CONTENT_LONG;",
    "        return this.data[OFFSET_MANUFACTURER_ID] == 0 ? OFFSET_CONTENT_LONG : OFFSET_CONTENT_SHORT;",
    "DeviceInquiry extended identity content offset")

replace_once(device_inquiry,
    "        return INQUIRY;\n",
    "        return INQUIRY.clone ();\n",
    "DeviceInquiry query defensive copy")

# MIDI callbacks should only address the eight controls registered by a mode.
# Reject invalid indices at the shared framework boundary instead of allowing
# malformed or stale dispatch to index the touched-state array.
abstract_mode = root / "src/main/java/de/mossgrabers/framework/featuregroup/AbstractMode.java"
replace_once(abstract_mode,
    "        this.isKnobTouched[knobIndex] = isTouched;\n",
    "        if (knobIndex < 0 || knobIndex >= this.isKnobTouched.length)\n"
    "            return;\n"
    "        this.isKnobTouched[knobIndex] = isTouched;\n",
    "AbstractMode touched-knob setter bounds guard")
replace_once(abstract_mode,
    "        return index < this.isKnobTouched.length && this.isKnobTouched[index];",
    "        return index >= 0 && index < this.isKnobTouched.length && this.isKnobTouched[index];",
    "AbstractMode touched-knob query bounds guard")

replace_java_method(abstract_mode,
    "    public void onDeactivate ()",
    """    public void onDeactivate ()
    {
        this.isActive = false;
        Arrays.fill (this.isKnobTouched, false);
    }""",
    "AbstractMode deactivation clears transient knob touches")

push_surface = root / "src/main/java/de/mossgrabers/controller/ableton/push/controller/PushControlSurface.java"
replace_once(push_surface,
    "        else\n"
    "        {\n"
    "            final int [] data = deviceInquiry.getData ();\n"
    "            if (data.length != 35)\n"
    "                return;\n\n"
    "            this.majorVersion = data[10] + data[9] * 10;\n"
    "            this.minorVersion = data[12] + data[11] * 10;\n"
    "            this.buildNumber = 0;\n"
    "            this.serialNumber = 0;\n"
    "            this.boardRevision = 0;\n"
    "        }",
    "        else\n"
    "        {\n"
    "            final Push1FirmwareVersion firmwareVersion = Push1FirmwareVersion.parse (deviceInquiry);\n"
    "            if (firmwareVersion == null)\n"
    "                return;\n\n"
    "            this.majorVersion = firmwareVersion.major ();\n"
    "            this.minorVersion = firmwareVersion.minor ();\n"
    "            this.buildNumber = 0;\n"
    "            this.serialNumber = 0;\n"
    "            this.boardRevision = 0;\n"
    "        }",
    "Push 1 firmware inquiry parser")

# API banks may return null for an empty layer slot. DeviceLayerMode already
# checks existence before selecting a first-row item, and must do the same
# before applying mute/solo to a second-row selector.
device_layer_mode = root / "src/main/java/de/mossgrabers/controller/ableton/push/mode/device/DeviceLayerMode.java"
# Device Chains receives eight physical ROW1 selectors. Ignore invalid callback
# indices and never light unrelated buttons as available chains.
device_chains_mode = root / "src/main/java/de/mossgrabers/controller/ableton/push/mode/device/DeviceChainsMode.java"
replace_once(device_chains_mode,
    "            if (index >= slotChains.length)\n"
    "                return;\n",
    "            if (index < 0 || index >= slotChains.length)\n"
    "                return;\n",
    "DeviceChainsMode first-row selection bounds guard")
replace_java_method(device_chains_mode, "public int getButtonColor", """    public int getButtonColor (final ButtonID buttonID)
    {
        final int index = this.isButtonRow (0, buttonID);
        if (index < 0)
            return super.getButtonColor (buttonID);

        final int existsColor = this.isPush2 ? PushColorManager.PUSH2_COLOR_YELLOW_LO : PushColorManager.PUSH1_COLOR_YELLOW_LO;
        final int offColor = this.isPush2 ? PushColorManager.PUSH2_COLOR_BLACK : PushColorManager.PUSH1_COLOR_BLACK;
        final String [] slotChains = this.model.getCursorDevice ().getSlotChains ();
        return index >= 0 && index < slotChains.length ? existsColor : offColor;
    }""", "DeviceChainsMode unrelated-button LED guard")

replace_once(device_layer_mode,
    "            final ILayer layer = this.bank.getItem (offset + index);\n"
    "            if (this.configuration.isMuteState ())\n",
    "            final ILayer layer = this.bank.getItem (offset + index);\n"
    "            if (layer == null || !layer.doesExist ())\n"
    "                return;\n"
    "            if (this.configuration.isMuteState ())\n",
    "DeviceLayerMode empty-slot mute/solo guard")
replace_once(device_layer_mode,
    "            final ILayer layer = this.bank.getItem (offset + index);\n"
    "            if (!layer.doesExist ())\n",
    "            final ILayer layer = this.bank.getItem (offset + index);\n"
    "            if (layer == null || !layer.doesExist ())\n",
    "DeviceLayerMode empty-slot first-row guard")
replace_once(device_layer_mode,
    "                    final ILayer layer = this.bank.getItem (offset + i);\n"
    "                    final ISendBank sendBank = layer.getSendBank ();\n",
    "                    final ILayer layer = this.bank.getItem (offset + i);\n"
    "                    if (layer == null || !layer.doesExist ())\n"
    "                        continue;\n"
    "                    final ISendBank sendBank = layer.getSendBank ();\n",
    "DeviceLayerMode empty-slot send-page guard")

configuration_mode = root / "src/main/java/de/mossgrabers/controller/ableton/push/mode/ConfigurationMode.java"
replace_once(configuration_mode,
    "import de.mossgrabers.framework.daw.data.IItem;\n",
    "import de.mossgrabers.framework.daw.data.IItem;\n"
    "import de.mossgrabers.framework.utils.StringUtils;\n",
    "ConfigurationMode StringUtils import")
replace_once(configuration_mode,
    '            display.setRow (3, " Warning:Low threshold maycause stuck pads ");',
    '            display.setRow (3, StringUtils.pad ("Low threshold maycause stuck pads!", 68));',
    "ConfigurationMode fixed-width LCD warning")


# Match Ableton Live 10 Push 1 sequencer feedback without changing note/clip engines:
# playhead is green in playback and red while recording; selected steps use the
# brightest available amber-orange Push 1 LED (#FF7F00); muted steps are pale yellow;
# soloed drum pads are dark blue.
sequencer_colors = root / "src/main/java/de/mossgrabers/framework/view/sequencer/AbstractSequencerView.java"
source = sequencer_colors.read_text()
replace_once(sequencer_colors,
    '    public static final String    COLOR_STEP_HILITE_CONTENT    = "COLOR_STEP_HILITE_CONTENT";\n',
    '    public static final String    COLOR_STEP_HILITE_CONTENT    = "COLOR_STEP_HILITE_CONTENT";\n'
    '    /** The color for the playhead while recording. */\n'
    '    public static final String    COLOR_STEP_HILITE_RECORD     = "COLOR_STEP_HILITE_RECORD";\n',
    "Sequencer recording playhead color")
source = sequencer_colors.read_text()
highlight = "                if (highlight)\n                    return COLOR_STEP_HILITE_CONTENT;"
if source.count(highlight) != 2:
    raise SystemExit("AbstractSequencerView: expected two content playhead branches")
sequencer_colors.write_text(source.replace(highlight,
    "                if (highlight)\n"
    "                    return this.model.hasRecordingState () ? COLOR_STEP_HILITE_RECORD : COLOR_STEP_HILITE_CONTENT;", 2))



# Selected notes must remain visible when the playhead crosses them. The same
# rule applies to sustained notes: every continuation pad inherits its start's
# edit highlight until the note ends.
source = sequencer_colors.read_text()
old = """                if (highlight)
                    return this.model.hasRecordingState () ? COLOR_STEP_HILITE_RECORD : COLOR_STEP_HILITE_CONTENT;
                if (isEdit (channel, step, note, editNotes))
                    return COLOR_STEP_SELECTED;"""
new = """                if (isEditOrContinuation (channel, step, note, editNotes))
                    return COLOR_STEP_SELECTED;
                if (highlight)
                    return this.model.hasRecordingState () ? COLOR_STEP_HILITE_RECORD : COLOR_STEP_HILITE_CONTENT;"""
if source.count(old) != 2:
    raise SystemExit("AbstractSequencerView: expected two selected-note color branches")
sequencer_colors.write_text(source.replace(old, new))

poly_sequencer = root / "src/main/java/de/mossgrabers/framework/view/sequencer/AbstractPolySequencerView.java"

# The upstream Poly view is a persistent model observer. API 17 exposes no
# removeNoteObserver method, so route note feedback only to the currently
# selected view. This keeps the inactive Poly engine's KeyManager untouched
# when the user switches to the classic sequencer or another view.
replace_once(poly_sequencer,
    "        tb.addNoteObserver (this.keyManager::call);",
    "        tb.addNoteObserver ((trackIndex, note, velocity) -> {\n"
    "            if (this.surface.getViewManager ().getActive () == this)\n"
    "                this.keyManager.call (trackIndex, note, velocity);\n"
    "        });",
    "Poly sequencer active-view note observer routing")

# Drum sequencer views also register a permanent API-17 note observer. Gate
# its pressed-key feedback to the active view; otherwise a note played in a
# different mode can repopulate the inactive Drum view after onDeactivate().
drum_view = root / "src/main/java/de/mossgrabers/framework/view/sequencer/AbstractDrumView.java"
replace_once(drum_view,
    "        tb.addNoteObserver (this::updateNote);",
    "        tb.addNoteObserver ((trackIndex, note, velocity) -> {\n"
    "            if (this.surface.getViewManager ().getActive () == this)\n"
    "                this.updateNote (trackIndex, note, velocity);\n"
    "        });",
    "Drum sequencer active-view note observer routing")

# A pad press can be interrupted by switching views before its release.
# Clear transient loop-selection and duplicate-source state on deactivation so
# the next visit cannot complete an abandoned gesture or copy an old step.
replace_once(drum_view,
    "    public void onDeactivate ()\n"
    "    {\n"
    "        super.onDeactivate ();",
    "    public void onDeactivate ()\n"
    "    {\n"
    "        this.loopPadPressed = -1;\n"
    "        this.copyNote = null;\n"
    "        this.keyManager.clearPressedKeys ();\n"
    "        super.onDeactivate ();",
    "Drum sequencer transient gesture cleanup")

source = poly_sequencer.read_text()
old = """                if (hilite)
                    return COLOR_STEP_HILITE_CONTENT;
                if (isChordEdit (channel, step, editNotes))
                    return COLOR_STEP_SELECTED;"""
new = """                if (isChordEdit (channel, step, editNotes))
                    return COLOR_STEP_SELECTED;
                if (hilite)
                    return COLOR_STEP_HILITE_CONTENT;"""
if source.count(old) != 2:
    raise SystemExit("AbstractPolySequencerView: expected two selected-step color branches")
poly_sequencer.write_text(source.replace(old, new))

replace_once(poly_sequencer,
    """    protected static boolean isChordEdit (final int channel, final int step, final List<NotePosition> editNotes)
    {
        for (final NotePosition editNote: editNotes)
        {
            if (editNote.getChannel () == channel && editNote.getStep () == step)
                return true;
        }
        return false;
    }""",
    """    protected boolean isChordEdit (final int channel, final int step, final List<NotePosition> editNotes)
    {
        final INoteClip clip = this.getClip ();
        for (final NotePosition editNote: editNotes)
        {
            if (editNote.getChannel () != channel || editNote.getStep () > step)
                continue;

            final NotePosition position = new NotePosition (channel, step, editNote.getNote ());
            for (int sourceStep = step; sourceStep >= editNote.getStep (); sourceStep--)
            {
                position.setStep (sourceStep);
                final StepState state = clip.getStep (position).getState ();
                if (state == StepState.START)
                {
                    if (sourceStep == editNote.getStep ())
                        return true;
                    break;
                }
                if (state == StepState.OFF)
                    break;
            }
        }
        return false;
    }""",
    "Poly sequencer edit highlight spans note continuations")

replace_once(sequencer_colors,
    """    protected static boolean isEdit (final int channel, final int step, final int note, final List<NotePosition> editNotes)
    {
        for (final NotePosition editNote: editNotes)
        {
            if (editNote.getChannel () == channel && editNote.getStep () == step && editNote.getNote () == note)
                return true;
        }
        return false;
    }""",
    """    protected static boolean isEdit (final int channel, final int step, final int note, final List<NotePosition> editNotes)
    {
        for (final NotePosition editNote: editNotes)
        {
            if (editNote.getChannel () == channel && editNote.getStep () == step && editNote.getNote () == note)
                return true;
        }
        return false;
    }


    /**
     * Test if a displayed continuation belongs to a note selected for editing.
     *
     * @param channel The MIDI channel
     * @param step The displayed step
     * @param note The MIDI note
     * @param editNotes The currently edited notes
     * @return True if the step belongs to an edited note
     */
    protected boolean isEditOrContinuation (final int channel, final int step, final int note, final List<NotePosition> editNotes)
    {
        if (isEdit (channel, step, note, editNotes))
            return true;

        // A selected note can only highlight the contiguous note that starts
        // at its own step. Find that start once, rather than rescanning the
        // same clip interval independently for every selected edit note.
        int earliestSelectedStep = Integer.MAX_VALUE;
        for (final NotePosition editNote: editNotes)
        {
            if (editNote.getChannel () != channel || editNote.getNote () != note || editNote.getStep () >= step)
                continue;
            earliestSelectedStep = Math.min (earliestSelectedStep, editNote.getStep ());
        }
        if (earliestSelectedStep == Integer.MAX_VALUE)
            return false;

        final INoteClip clip = this.getClip ();
        final NotePosition position = new NotePosition (channel, step, note);
        for (int sourceStep = step; sourceStep >= earliestSelectedStep; sourceStep--)
        {
            position.setStep (sourceStep);
            final StepState state = clip.getStep (position).getState ();
            if (state == StepState.START)
            {
                for (final NotePosition editNote: editNotes)
                    if (editNote.getChannel () == channel && editNote.getNote () == note
                            && editNote.getStep () == sourceStep)
                        return true;
                return false;
            }
            if (state == StepState.OFF)
                return false;
        }
        return false;
    }""",
    "Classic sequencer edit highlight spans note continuations")

drum_view = root / "src/main/java/de/mossgrabers/framework/view/sequencer/AbstractDrumView.java"
replace_once(drum_view,
    '    public static final String COLOR_PAD_SELECTED    = "COLOR_PAD_SELECTED";\n',
    '    public static final String COLOR_PAD_SELECTED    = "COLOR_PAD_SELECTED";\n'
    '    /** The color ID for a soloed drum pad. */\n'
    '    public static final String COLOR_PAD_SOLO        = "COLOR_PAD_SOLO";\n',
    "Drum solo pad color")
replace_once(drum_view,
    "        if (drumPad.isMute () || drumPadBank.hasSoloedPads () && !drumPad.isSolo ())\n"
    "            return AbstractDrumView.COLOR_PAD_MUTED;\n"
    "        return this.getPadContentColor (drumPad);",
    "        if (drumPad.isMute () || drumPadBank.hasSoloedPads () && !drumPad.isSolo ())\n"
    "            return AbstractDrumView.COLOR_PAD_MUTED;\n"
    "        if (drumPad.isSolo ())\n"
    "            return AbstractDrumView.COLOR_PAD_SOLO;\n"
    "        return this.getPadContentColor (drumPad);",
    "Drum solo state has dedicated Push 1 feedback")

push_colors = root / "src/main/java/de/mossgrabers/controller/ableton/push/controller/PushColorManager.java"
source = push_colors.read_text()
replace_once(push_colors,
    "        this.registerColorIndex (AbstractSequencerView.COLOR_STEP_HILITE_CONTENT, isPush2 ? PUSH2_COLOR2_GREEN_HI : PUSH1_COLOR2_GREEN_HI);\n",
    "        this.registerColorIndex (AbstractSequencerView.COLOR_STEP_HILITE_CONTENT, isPush2 ? PUSH2_COLOR2_GREEN_HI : PUSH1_COLOR2_GREEN_HI);\n"
    "        this.registerColorIndex (AbstractSequencerView.COLOR_STEP_HILITE_RECORD, isPush2 ? PUSH2_COLOR2_RED_HI : PUSH1_COLOR2_RED_HI);\n",
    "Push 1 recording playhead LED mapping")
for old, new, label in (
    ("this.registerColorIndex (AbstractSequencerView.COLOR_STEP_MUTED, isPush2 ? PUSH2_COLOR2_GREY_MD : PUSH1_COLOR2_GREY_MD);",
     "this.registerColorIndex (AbstractSequencerView.COLOR_STEP_MUTED, isPush2 ? PUSH2_COLOR2_GREY_MD : PUSH1_COLOR2_YELLOW_LO);", "Push 1 muted step color"),
    ("this.registerColorIndex (AbstractSequencerView.COLOR_STEP_MUTED_CONT, isPush2 ? PUSH2_COLOR2_GREY_LO : PUSH1_COLOR2_GREY_LO);",
     "this.registerColorIndex (AbstractSequencerView.COLOR_STEP_MUTED_CONT, isPush2 ? PUSH2_COLOR2_GREY_LO : PUSH1_COLOR2_YELLOW_LO);", "Push 1 muted continuation color"),
    ("this.registerColorIndex (AbstractSequencerView.COLOR_STEP_SELECTED, isPush2 ? PUSH2_COLOR2_YELLOW_HI : PUSH1_COLOR2_YELLOW_HI);",
     "this.registerColorIndex (AbstractSequencerView.COLOR_STEP_SELECTED, isPush2 ? PUSH2_COLOR2_YELLOW_HI : 96);", "Push 1 selected step amber color"),
    ("this.registerColorIndex (AbstractDrumView.COLOR_PAD_SELECTED, isPush2 ? PUSH2_COLOR2_BLUE_HI : PUSH1_COLOR2_BLUE_HI);",
     "this.registerColorIndex (AbstractDrumView.COLOR_PAD_SELECTED, isPush2 ? PUSH2_COLOR2_BLUE_HI : 3);\n        this.registerColorIndex (AbstractDrumView.COLOR_PAD_SOLO, isPush2 ? PUSH2_COLOR2_BLUE_LO : PUSH1_COLOR2_BLUE_LO);", "Push 1 solo pad color"),
):
    replace_once(push_colors, old + "\n", new + "\n", label)


# Keep the Push 1 sequencer's top navigation row distinct from note and playhead
# feedback. Warm coral/rose shades preserve inactive, active and selected-page
# states without reusing the reserved blue, yellow or green status families.
for page_state, color in (
    ("COLOR_PAGE", "PUSH1_COLOR2_RED_AMBER"),
    ("COLOR_ACTIVE_PAGE", "PUSH1_COLOR2_ROSE"),
    ("COLOR_SELECTED_PAGE", "PUSH1_COLOR2_MAGENTA_PINK"),
):
    page_source = push_colors.read_text()
    prefix = f"this.registerColorIndex (AbstractSequencerView.{page_state}, "
    matches = [line for line in page_source.splitlines(keepends=True) if line.strip().startswith(prefix)]
    if len(matches) != 1:
        raise SystemExit(f"Push 1 {page_state}: expected exactly one color registration")
    updated_line = f"        {prefix}{color});\n"
    if matches[0] != updated_line:
        push_colors.write_text(page_source.replace(matches[0], updated_line, 1))


# Root notes in the piano layout must inherit the selected track color on every row.
piano_helper = root / "src/main/java/de/mossgrabers/framework/view/PianoViewHelper.java"
replace_once(piano_helper,
    "                final int color;\n"
    "                if (row % 2 == 0)",
    "                final int color;\n"
    "                if (keyManager.isKeyPressed (n))\n"
    "                    color = playKeyColor;\n"
    "                else if (Scales.SCALE_COLOR_OCTAVE.equals (keyManager.getColor (n)))\n"
    "                    color = colorManager.getColorIndex (AbstractView.replaceOctaveColorWithTrackColor (track, Scales.SCALE_COLOR_OCTAVE));\n"
    "                else if (row % 2 == 0)",
    "PianoViewHelper root notes follow selected track color")


# Add Track keeps its existing LCD layout, but the physical button rows follow
# the corresponding screen halves: ROW1 selects the upper Instrument choices;
# ROW2 selects the lower Audio/Effect choices. Patch the upstream mode in place
# during deterministic assembly; do not introduce a parallel mode override.
add_track_mode = root / "src/main/java/de/mossgrabers/controller/ableton/push/mode/track/AddTrackMode.java"
replace_java_method(add_track_mode, "public void onFirstRow", '''    public void onFirstRow (final int index, final ButtonEvent event)
    {
        if (event != ButtonEvent.UP)
            return;

        String channelName = null;
        final List<IDeviceMetadata> devices = new ArrayList<> ();
        if (index > 0)
        {
            final PushConfiguration conf = this.surface.getConfiguration ();
            final Optional<IDeviceMetadata> instrumentFavorite = conf.getInstrumentFavorite (index - 1);
            if (instrumentFavorite.isPresent ())
            {
                final IDeviceMetadata deviceMetadata = instrumentFavorite.get ();
                devices.add (deviceMetadata);
                channelName = deviceMetadata.name ();
            }
        }

        this.model.getTrackBank ().addChannel (ChannelType.INSTRUMENT, channelName, devices);
        this.surface.getModeManager ().restore ();
    }''', "AddTrack ROW1 Instrument selection")
replace_java_method(add_track_mode, "public void onSecondRow", '''    public void onSecondRow (final int index, final ButtonEvent event)
    {
        if (event != ButtonEvent.UP)
            return;

        final PushConfiguration conf = this.surface.getConfiguration ();
        final List<IDeviceMetadata> devices = new ArrayList<> ();
        final ChannelType channelType;
        String channelName = null;

        if (index < 4)
        {
            channelType = ChannelType.AUDIO;
            if (index > 0)
            {
                final Optional<IDeviceMetadata> audioFavorite = conf.getAudioFavorite (index - 1);
                if (audioFavorite.isPresent ())
                {
                    final IDeviceMetadata deviceMetadata = audioFavorite.get ();
                    devices.add (deviceMetadata);
                    channelName = deviceMetadata.name ();
                }
            }
        }
        else
        {
            channelType = ChannelType.EFFECT;
            if (index > 4)
            {
                final Optional<IDeviceMetadata> effectFavorite = conf.getEffectFavorite (index - 5);
                if (effectFavorite.isPresent ())
                {
                    final IDeviceMetadata deviceMetadata = effectFavorite.get ();
                    devices.add (deviceMetadata);
                    channelName = deviceMetadata.name ();
                }
            }
        }

        this.model.getTrackBank ().addChannel (channelType, channelName, devices);
        this.surface.getModeManager ().restore ();
    }''', "AddTrack ROW2 Audio/Effect selection")
replace_java_method(add_track_mode, "public int getButtonColor", '''    public int getButtonColor (final ButtonID buttonID)
    {
        int index = this.isButtonRow (0, buttonID);
        if (index >= 0)
            return this.isPush2 ? (index == 0 ? PushColorManager.PUSH2_COLOR2_YELLOW_HI : PushColorManager.PUSH2_COLOR2_YELLOW_LO) : PushColorManager.PUSH1_COLOR_YELLOW_MD;

        index = this.isButtonRow (1, buttonID);
        if (index >= 0)
        {
            if (index == 0)
                return this.isPush2 ? PushColorManager.PUSH2_COLOR2_GREEN_HI : PushColorManager.PUSH1_COLOR2_GREEN_HI;
            if (index < 4)
                return this.isPush2 ? PushColorManager.PUSH2_COLOR2_GREEN_LO : PushColorManager.PUSH1_COLOR2_GREEN_LO;
            if (index == 4)
                return this.isPush2 ? PushColorManager.PUSH2_COLOR2_AMBER_HI : PushColorManager.PUSH1_COLOR2_AMBER_HI;
            return this.isPush2 ? PushColorManager.PUSH2_COLOR2_AMBER_LO : PushColorManager.PUSH1_COLOR2_AMBER_LO;
        }

        return this.colorManager.getColorIndex (AbstractFeatureGroup.BUTTON_COLOR_OFF);
    }''', "AddTrack LED row mapping")

# Apply the small, reviewed Push 1 protocol override maintained by this project.
shutil.copytree(root / "overrides/java", root / "src/main/java", dirs_exist_ok=True)

# Keep note-grid offsets independent for each global track position. The
# selection observer's visible slot index changes when the bank is scrolled;
# IItem.getPosition() supplies the global track position instead.
# Accent mode exposes one editable value at encoder 8 only. The other seven
# encoders have no displayed parameter and must not mutate the fixed-velocity
# setting when a stale or unexpected MIDI event reaches the mode.
accent_mode = root / "src/main/java/de/mossgrabers/controller/ableton/push/mode/AccentMode.java"
replace_java_method(accent_mode, "    public void onKnobValue",
    """    public void onKnobValue (final int index, final int value)
    {
        if (index != 7)
            return;

        final IValueChanger valueChanger = this.model.getValueChanger ();
        final PushConfiguration config = this.surface.getConfiguration ();
        final int fixedAccentValue = config.getFixedAccentValue ();
        final int changedValue = valueChanger.changeValue (value, fixedAccentValue, -100, 128);
        config.setFixedAccentValue (Math.max (1, Math.min (127, changedValue)));
    }""", "Push 1 Accent encoder ownership and velocity bounds")

setup = root / "src/main/java/de/mossgrabers/controller/ableton/push/PushControllerSetup.java"
source = setup.read_text()
replace_once(source_path := setup,
    "import de.mossgrabers.controller.ableton.push.controller.PushControlSurface;\n",
    "import de.mossgrabers.controller.ableton.push.controller.PushControlSurface;\n"
    "import de.mossgrabers.controller.ableton.push.controller.PushTrackScaleState;\n",
    "Push per-track scale-state import")
replace_once(source_path,
    "public class PushControllerSetup extends AbstractControllerSetup<PushControlSurface, PushConfiguration>\n{\n",
    "public class PushControllerSetup extends AbstractControllerSetup<PushControlSurface, PushConfiguration>\n{\n"
    "    private final PushTrackScaleState trackScaleState = new PushTrackScaleState ();\n",
    "Push per-track scale-state owner")
replace_once(source_path,
    "        trackBank.addSelectionObserver ( (index, isSelected) -> this.handleTrackChange (isSelected));",
    "        trackBank.addSelectionObserver ((index, isSelected) -> {\n"
    "            if (isSelected)\n"
    "            {\n"
    "                // Resolve the global track position from the selected bank slot.\n"
    "                final int position = trackBank.getItem (index).getPosition ();\n"
    "                this.trackScaleState.onTrackSelected (\"instrument\", position, this.scales);\n"
    "            }\n"
    "            this.handleTrackChange (isSelected);\n"
    "        });",
    "Instrument track note-grid state restoration")
replace_once(source_path,
    "        });\n        final ITrackBank effectTrackBank = this.model.getEffectTrackBank ();",
    "        });\n"
    "        if (trackBank.getSelectedItem ().isPresent ())\n"
    "            this.trackScaleState.onTrackSelected (\"instrument\", trackBank.getSelectedItem ().map (track -> track.getPosition ()).orElse (-1), this.scales);\n"
    "        final ITrackBank effectTrackBank = this.model.getEffectTrackBank ();",
    "Initialize selected instrument track note-grid state")
replace_once(source_path,
    "            effectTrackBank.addSelectionObserver ( (index, isSelected) -> this.handleTrackChange (isSelected));",
    "            effectTrackBank.addSelectionObserver ((index, isSelected) -> {\n"
    "                if (isSelected)\n"
    "                {\n"
    "                    // Resolve the global track position from the selected bank slot.\n"
    "                    final int position = effectTrackBank.getItem (index).getPosition ();\n"
    "                    this.trackScaleState.onTrackSelected (\"effect\", position, this.scales);\n"
    "                }\n"
    "                this.handleTrackChange (isSelected);\n"
    "            });",
    "Effect track note-grid state restoration")



push_display = root / "src/main/java/de/mossgrabers/controller/ableton/push/controller/Push1Display.java"
replace_once(push_display,
    "    private static final String [] SYSEX_MESSAGE =\n"
    "    {\n"
    "        \"F0 47 7F 15 18 00 45 00 \",\n"
    "        \"F0 47 7F 15 19 00 45 00 \",\n"
    "        \"F0 47 7F 15 1A 00 45 00 \",\n"
    "        \"F0 47 7F 15 1B 00 45 00 \"\n"
    "    };\n",
    "", "Push1Display protocol header ownership")
replace_once(push_display,
    "        this.output.sendSysex (Push1Display.SYSEX_MESSAGE[row] + StringUtils.asciiToHex (text) + \"F7\");",
    "        this.output.sendSysex (Push1DisplayProtocol.encodeLine (row, Push1DisplayText.fit (text, 68)));",
    "Push1Display SysEx protocol delegation")
replace_once(push_display,
    "    private final int              maxParameterValue;",
    "    private final int              maxParameterValue;\n"
    "    private boolean                compactNotification;",
    "Push1Display compact notification state")
replace_once(push_display,
    "    public void writeLine (final int row, final String text)\n"
    "    {\n"
    "        this.output.sendSysex (Push1DisplayProtocol.encodeLine (row, Push1DisplayText.fit (text, 68)));\n"
    "    }",
    "    public void writeLine (final int row, final String text)\n"
    "    {\n"
    "        this.output.sendSysex (Push1DisplayProtocol.encodeLine (row, Push1DisplayText.fit (text, 68)));\n"
    "    }\n\n"
    "    /** {@inheritDoc} */\n"
    "    @Override\n"
    "    protected void notifyOnDisplay (final String message)\n"
    "    {\n"
    "        this.compactNotification = message.codePointCount (0, message.length ()) <= 17;\n"
    "        super.notifyOnDisplay (message);\n"
    "    }\n\n"
    "    /** {@inheritDoc} */\n"
    "    @Override\n"
    "    public void flush ()\n"
    "    {\n"
    "        if (this.compactNotification && this.isNotificationActive ())\n"
    "        {\n"
    "            final String trimmed = this.notificationMessage.trim ();\n"
    "            final String row0 = this.currentMessage[0] == null ? this.emptyLine : this.currentMessage[0];\n"
    "            final String row1 = this.currentMessage[1] == null ? this.emptyLine : this.currentMessage[1];\n"
    "            this.updateLine (0, Push1DisplayText.overlayRightBlock (row0, trimmed));\n"
    "            this.updateLine (1, Push1DisplayText.overlayRightBlock (row1, \"\"));\n"
    "            return;\n"
    "        }\n"
    "        super.flush ();\n"
    "    }\n\n"
    "    /** {@inheritDoc} */\n"
    "    @Override\n"
    "    public void forceFlush ()\n"
    "    {\n"
    "        this.compactNotification = false;\n"
    "        super.forceFlush ();\n"
    "    }",
    "Push1Display compact notification overlay")

# Clamp parameter values before formatting the eight LCD bar cells. The
# upstream overlay calculation indexes one cell beyond the array when both
# the base and modulated values reach their maximum.
replace_once(push_display,
    "    public static String formatValue (final int value, final int maxParam)\n"
    "    {\n"
    "        final StringBuilder n = new StringBuilder ();\n"
    "        Arrays.asList (fillFields (value, maxParam)).forEach (n::append);\n"
    "        return n.toString ();\n"
    "    }",
    "    public static String formatValue (final int value, final int maxParam)\n"
    "    {\n"
    "        return Push1DisplayValueFormatter.formatValue (value, maxParam, BARS_NON, BARS_ONE, BARS_TWO);\n"
    "    }",
    "Push 1 bounded value bar formatting")
replace_once(push_display,
    "    public static String formatValue (final int modulated, final int value, final int maxParam)\n"
    "    {\n"
    "        final String [] fields = fillFields (value, maxParam);\n\n"
    "        final int noOfBarsModulated = (int) Math.round (16.0 * modulated / maxParam);\n"
    "        final int pos = noOfBarsModulated / 2;\n"
    "        if (noOfBarsModulated % 2 == 0)\n"
    "        {\n"
    "            if (pos > 0)\n"
    "            {\n"
    "                if (fields[pos - 1].charAt (0) == BARS_NON.charAt (0))\n"
    "                    fields[pos - 1] = BARS_ONE_L;\n"
    "                else if (fields[pos].charAt (0) == BARS_ONE.charAt (0))\n"
    "                    fields[pos - 1] = BARS_TWO;\n"
    "            }\n"
    "        }\n"
    "        else\n"
    "        {\n"
    "            if (fields[pos].charAt (0) == BARS_NON.charAt (0))\n"
    "                fields[pos] = BARS_ONE;\n"
    "            else\n"
    "                fields[pos] = BARS_TWO;\n"
    "        }\n\n"
    "        final StringBuilder n = new StringBuilder ();\n"
    "        Arrays.asList (fields).forEach (n::append);\n"
    "        return n.toString ();\n"
    "    }",
    "    public static String formatValue (final int modulated, final int value, final int maxParam)\n"
    "    {\n"
    "        return Push1DisplayValueFormatter.formatModulatedValue (modulated, value, maxParam, BARS_NON, BARS_ONE, BARS_TWO, BARS_ONE_L);\n"
    "    }",
    "Push 1 bounded modulated value bar formatting")
replace_once(push_display,
    "    private static String [] fillFields (final int value, final int maxParam)\n"
    "    {\n"
    "        final String [] fields = new String [8];\n"
    "        Arrays.fill (fields, Push1Display.BARS_NON);\n\n"
    "        final int noOfBars = (int) Math.round (16.0 * value / maxParam);\n"
    "        int count;\n"
    "        for (count = 0; count < noOfBars / 2; count++)\n"
    "            fields[count] = Push1Display.BARS_TWO;\n"
    "        if (noOfBars % 2 == 1)\n"
    "            fields[count] = Push1Display.BARS_ONE;\n\n"
    "        return fields;\n"
    "    }\n\n\n",
    "",
    "Remove unbounded Push 1 bar helper")

replace_once(push_display,
    "import java.util.Arrays;\n",
    "",
    "Remove obsolete Push1Display Arrays import")

# Make the physical four-module LCD geometry a single production contract.
replace_once(push_display,
    "        super (host, output, 4 /* No of rows */, 8 /* No of cells */, 68 /* No of characters */);",
    "        super (host, output, Push1DisplayLayout.ROWS, Push1DisplayLayout.CELLS_PER_ROW, Push1DisplayLayout.COLUMNS);",
    "Push 1 physical LCD geometry")
replace_once(push_display,
    "        this.cells[row * this.noOfCells + column] = column % 2 == 0 ? \"         \" : \"        \";",
    "        this.cells[Push1DisplayLayout.cellIndex (row, column)] = \" \".repeat (Push1DisplayLayout.cellWidth (column));",
    "Push 1 alternating LCD cell widths")
replace_once(push_display,
    "        final String t = text.replace (Push1Display.BARS_NON, \"-\").replace (Push1Display.BARS_ONE, \"|\").replace (Push1Display.BARS_TWO, \"|\").replace (Push1Display.BARS_ONE_L, \"|\").replace (Push1Display.SELECT_ARROW, \">\").replace (Push1Display.RIGHT_ARROW, \">\");\n"
    "        final StringBuilder sb = new StringBuilder (t.length ());\n"
    "        int beginIndex = 0;\n"
    "        int endIndex = 17;\n"
    "        for (int i = 0; i < 4; i++)\n"
    "        {\n"
    "            sb.append (t.substring (beginIndex, endIndex));\n"
    "            beginIndex += 17;\n"
    "            endIndex += 17;\n"
    "            if (i != 3)\n"
    "                sb.append (' ');\n"
    "        }",
    "        final String t = text.replace (Push1Display.BARS_NON, \"-\").replace (Push1Display.BARS_ONE, \"|\").replace (Push1Display.BARS_TWO, \"|\").replace (Push1Display.BARS_ONE_L, \"|\").replace (Push1Display.SELECT_ARROW, \">\").replace (Push1Display.RIGHT_ARROW, \">\");\n"
    "        return Push1DisplayLayout.separateModulesForSimulator (t);",
    "Push 1 simulator display module segmentation")
replace_once(push_display,
    "        return sb.toString ();\n"
    "    }\n\n\n"
    "    /** {@inheritDoc} */\n"
    "    @Override\n"
    "    public void writeLine",
    "    }\n\n\n"
    "    /** {@inheritDoc} */\n"
    "    @Override\n"
    "    public void writeLine",
    "Push 1 simulator module renderer return")
replace_once(push_display,
    "        this.output.sendSysex (Push1DisplayProtocol.encodeLine (row, Push1DisplayText.fit (text, 68)));",
    "        this.output.sendSysex (Push1DisplayProtocol.encodeLine (row, Push1DisplayLayout.fitRow (text)));",
    "Push 1 LCD row geometry")

# Keep all logical cells within their physical 8/9-character LCD boundaries.
replace_once(push_display,
    "        final int cell = 2 * block;\n"
    "        if (value.length () > 9)\n"
    "        {\n"
    "            this.cells[row * 8 + cell] = value.substring (0, 9);\n"
    "            this.cells[row * 8 + cell + 1] = StringUtils.pad (value.substring (9), 8, ' ');\n"
    "        }\n"
    "        else\n"
    "        {\n"
    "            this.cells[row * 8 + cell] = StringUtils.pad (value, 9, ' ');\n"
    "            this.clearCell (row, cell + 1);\n"
    "        }",
    "        final int cell = 2 * block;\n"
    "        final int firstCell = Push1DisplayLayout.firstCellForBlock (block);\n"
    "        final int index = Push1DisplayLayout.cellIndex (row, firstCell);\n"
    "        final String fitted = Push1DisplayLayout.fitBlock (value);\n"
    "        this.cells[index] = fitted.substring (0, Push1DisplayLayout.cellWidth (firstCell));\n"
    "        this.cells[index + 1] = fitted.substring (Push1DisplayLayout.cellWidth (firstCell));",
    "Push1Display dynamic 17-character block fitting")
replace_once(push_display,
    "        this.cells[row * 8 + cell] = StringUtils.pad (value, 8, ' ') + (cell % 2 == 0 ? \" \" : \"\");",
    "        this.cells[row * 8 + cell] = Push1DisplayText.fit (value, 8) + (cell % 2 == 0 ? \" \" : \"\");",
    "Push1Display dynamic cell fitting")
replace_once(push_display,
    "        this.cells[row * 8 + cell] = Push1DisplayText.fit (value, 8) + (cell % 2 == 0 ? \" \" : \"\");",
    "        this.cells[Push1DisplayLayout.cellIndex (row, cell)] = Push1DisplayLayout.fitCell (value, cell);",
    "Push 1 geometry-aware logical cell fitting")

# Keep Push 1 pan bars bounded at both ends of the eight-cell LCD field.
replace_once(push_display,
    "    private static String formatPan (final int pan, final int maxParam)\n"
    "    {\n"
    "        final int middle = maxParam / 2;\n"
    "        if (pan == middle)\n"
    "            return Push1Display.NON_4 + Push1Display.NON_4;\n"
    "        final boolean isLeft = pan < middle;\n"
    "        final int pos = isLeft ? middle - pan : pan - middle;\n"
    "        final int noOfBars = 16 * pos / maxParam;\n"
    "        StringBuilder n = new StringBuilder ();\n"
    "        for (int i = 0; i < noOfBars / 2; i++)\n"
    "            n.append (BARS_TWO);\n"
    "        if (pan >= maxParam - 1)\n"
    "            n.append (BARS_TWO);\n"
    "        else if (noOfBars % 2 == 1)\n"
    "            n.append (isLeft ? Push1Display.BARS_ONE_L : Push1Display.BARS_ONE);\n"
    "        n = new StringBuilder (Push1Display.NON_4).append (StringUtils.pad (n.toString (), 4, Push1Display.BARS_NON.charAt (0)));\n"
    "        return isLeft ? n.reverse ().toString () : n.toString ();\n"
    "    }",
    "    private static String formatPan (final int pan, final int maxParam)\n"
    "    {\n"
    "        return Push1DisplayValueFormatter.formatPan (pan, maxParam, BARS_NON, BARS_ONE, BARS_TWO, BARS_ONE_L);\n"
    "    }",
    "Push 1 bounded pan bar formatting")

# Port the API-17-compatible DrivenByMoss 19.2.2 ribbon improvements:
# Delete+touchstrip resets the active parameter, including the last-touched target.
# DrivenByMoss 19.2.2 already implements Delete+touchstrip reset.

touchstrip = root / "src/main/java/de/mossgrabers/controller/ableton/push/command/pitchbend/TouchstripCommand.java"
replace_once(touchstrip,
    "import de.mossgrabers.framework.command.core.AbstractPitchbendCommand;\n",
    "import de.mossgrabers.framework.command.core.AbstractPitchbendCommand;\n"
    "import de.mossgrabers.framework.controller.ButtonID;\n",
    "TouchstripCommand Delete binding")
replace_once(touchstrip,
    "import de.mossgrabers.framework.daw.midi.INoteRepeat;\n",
    "import de.mossgrabers.framework.daw.midi.INoteInput;\n"
    "import de.mossgrabers.framework.daw.midi.INoteRepeat;\n",
    "TouchstripCommand MIDI input guard")
replace_once(touchstrip,
    "            final INoteRepeat noteRepeat = this.surface.getMidiInput ().getDefaultNoteInput ().getNoteRepeat ();\n"
    "            if (ribbonNoteRepeat == PushConfiguration.NOTE_REPEAT_PERIOD)\n"
    "                noteRepeat.setPeriod (value);\n"
    "            else\n"
    "                noteRepeat.setNoteLength (value);\n"
    "            return;",
    "            final INoteInput defaultNoteInput = this.surface.getMidiInput ().getDefaultNoteInput ();\n"
    "            final INoteRepeat noteRepeat = defaultNoteInput == null ? null : defaultNoteInput.getNoteRepeat ();\n"
    "            if (noteRepeat == null)\n"
    "                return;\n"
    "            if (ribbonNoteRepeat == PushConfiguration.NOTE_REPEAT_PERIOD)\n"
    "                noteRepeat.setPeriod (value);\n"
    "            else\n"
    "                noteRepeat.setNoteLength (value);\n"
    "            return;",
    "TouchstripCommand null-safe note-repeat input")
replace_once(touchstrip,
    "    protected void handleRibbonMode (final int data1, final int data2, final PushConfiguration config)\n"
    "    {\n"
    "        switch (config.getRibbonMode ())",
    "    protected void handleRibbonMode (final int data1, final int data2, final PushConfiguration config)\n"
    "    {\n"
    "        final boolean isReset = this.surface.isDeletePressed ();\n"
    "        if (isReset)\n"
    "            this.surface.setTriggerConsumed (ButtonID.DELETE);\n\n"
    "        switch (config.getRibbonMode ())",
    "TouchstripCommand reset modifier")
replace_once(touchstrip,
    "            case PushConfiguration.RIBBON_MODE_FADER:\n"
    "                this.model.getCursorTrack ().setVolume (this.model.getValueChanger ().toDAWValue (data2));\n"
    "                return;",
    "            case PushConfiguration.RIBBON_MODE_FADER:\n"
    "                final IParameter volumeParameter = this.model.getCursorTrack ().getVolumeParameter ();\n"
    "                if (isReset)\n"
    "                    volumeParameter.resetValue ();\n"
    "                else\n"
    "                    volumeParameter.setValue (this.model.getValueChanger ().toDAWValue (data2));\n"
    "                return;",
    "TouchstripCommand fader reset")
# Upstream 19.2.2 already handles Delete reset for last-touched parameters.
replace_once(touchstrip,
    "            final INoteRepeat noteRepeat = this.surface.getMidiInput ().getDefaultNoteInput ().getNoteRepeat ();\n"
    "            final double value = ribbonNoteRepeat == PushConfiguration.NOTE_REPEAT_PERIOD ? noteRepeat.getPeriod () : noteRepeat.getNoteLength ();",
    "            final INoteInput defaultNoteInput = this.surface.getMidiInput ().getDefaultNoteInput ();\n"
    "            final INoteRepeat noteRepeat = defaultNoteInput == null ? null : defaultNoteInput.getNoteRepeat ();\n"
    "            if (noteRepeat == null)\n"
    "            {\n"
    "                this.surface.setRibbonValue (0);\n"
    "                return;\n"
    "            }\n"
    "            final double value = ribbonNoteRepeat == PushConfiguration.NOTE_REPEAT_PERIOD ? noteRepeat.getPeriod () : noteRepeat.getNoteLength ();",
    "TouchstripCommand null-safe note-repeat feedback")

# Bitwig may expose the default note input before its optional Note Repeat
# service exists. Do not let configuration observer initialization dereference
# that absent service.
note_repeat_setup = root / "src/main/java/de/mossgrabers/framework/controller/AbstractControllerSetup.java"
replace_once(note_repeat_setup,
    "        final INoteRepeat noteRepeat = defaultNoteInput.getNoteRepeat ();\n"
    "        conf.addSettingObserver (AbstractConfiguration.NOTEREPEAT_ACTIVE, () -> noteRepeat.setActive (conf.isNoteRepeatActive ()));\n"
    "        conf.addSettingObserver (AbstractConfiguration.NOTEREPEAT_PERIOD, () -> noteRepeat.setPeriod (conf.getNoteRepeatPeriod ().getValue ()));\n"
    "        if (this.host.supports (Capability.NOTE_REPEAT_LENGTH))\n"
    "            conf.addSettingObserver (AbstractConfiguration.NOTEREPEAT_LENGTH, () -> noteRepeat.setNoteLength (conf.getNoteRepeatLength ().getValue ()));\n"
    "        if (this.host.supports (Capability.NOTE_REPEAT_MODE))\n"
    "            conf.addSettingObserver (AbstractConfiguration.NOTEREPEAT_MODE, () -> noteRepeat.setMode (conf.getNoteRepeatMode ()));\n"
    "        if (this.host.supports (Capability.NOTE_REPEAT_OCTAVES))\n"
    "            conf.addSettingObserver (AbstractConfiguration.NOTEREPEAT_OCTAVE, () -> noteRepeat.setOctaves (conf.getNoteRepeatOctave ()));",
    "        conf.addSettingObserver (AbstractConfiguration.NOTEREPEAT_ACTIVE, () -> {\n"
    "            final INoteRepeat repeat = defaultNoteInput.getNoteRepeat ();\n"
    "            if (repeat != null)\n"
    "                repeat.setActive (conf.isNoteRepeatActive ());\n"
    "        });\n"
    "        conf.addSettingObserver (AbstractConfiguration.NOTEREPEAT_PERIOD, () -> {\n"
    "            final INoteRepeat repeat = defaultNoteInput.getNoteRepeat ();\n"
    "            if (repeat != null)\n"
    "                repeat.setPeriod (conf.getNoteRepeatPeriod ().getValue ());\n"
    "        });\n"
    "        if (this.host.supports (Capability.NOTE_REPEAT_LENGTH))\n"
    "            conf.addSettingObserver (AbstractConfiguration.NOTEREPEAT_LENGTH, () -> {\n"
    "                final INoteRepeat repeat = defaultNoteInput.getNoteRepeat ();\n"
    "                if (repeat != null)\n"
    "                    repeat.setNoteLength (conf.getNoteRepeatLength ().getValue ());\n"
    "            });\n"
    "        if (this.host.supports (Capability.NOTE_REPEAT_MODE))\n"
    "            conf.addSettingObserver (AbstractConfiguration.NOTEREPEAT_MODE, () -> {\n"
    "                final INoteRepeat repeat = defaultNoteInput.getNoteRepeat ();\n"
    "                if (repeat != null)\n"
    "                    repeat.setMode (conf.getNoteRepeatMode ());\n"
    "            });\n"
    "        if (this.host.supports (Capability.NOTE_REPEAT_OCTAVES))\n"
    "            conf.addSettingObserver (AbstractConfiguration.NOTEREPEAT_OCTAVE, () -> {\n"
    "                final INoteRepeat repeat = defaultNoteInput.getNoteRepeat ();\n"
    "                if (repeat != null)\n"
    "                    repeat.setOctaves (conf.getNoteRepeatOctave ());\n"
    "            });\n"
    "        final INoteRepeat repeat = defaultNoteInput.getNoteRepeat ();\n"
    "        if (repeat != null)\n"
    "        {\n"
    "            repeat.setActive (conf.isNoteRepeatActive ());\n"
    "            repeat.setPeriod (conf.getNoteRepeatPeriod ().getValue ());\n"
    "            if (this.host.supports (Capability.NOTE_REPEAT_LENGTH))\n"
    "                repeat.setNoteLength (conf.getNoteRepeatLength ().getValue ());\n"
    "            if (this.host.supports (Capability.NOTE_REPEAT_MODE))\n"
    "                repeat.setMode (conf.getNoteRepeatMode ());\n"
    "            if (this.host.supports (Capability.NOTE_REPEAT_OCTAVES))\n"
    "                repeat.setOctaves (conf.getNoteRepeatOctave ());\n"
    "        }",
    "Controller setup dynamically resolves optional Note Repeat service and all settings")

# Harden Push 1 note-repeat against MIDI-input initialization and capability gaps.
note_repeat = root / "src/main/java/de/mossgrabers/controller/ableton/push/mode/NoteRepeatMode.java"
replace_once(note_repeat,
    "    private final INoteRepeat noteRepeat;\n",
    "    private INoteRepeat       noteRepeat;\n",
    "NoteRepeatMode mutable input binding")
replace_once(note_repeat,
    "        final INoteInput defaultNoteInput = surface.getMidiInput ().getDefaultNoteInput ();\n"
    "        this.noteRepeat = defaultNoteInput == null ? null : defaultNoteInput.getNoteRepeat ();",
    "        this.refreshNoteRepeat ();",
    "NoteRepeatMode lazy input binding")
replace_once(note_repeat,
    "    /** {@inheritDoc} */\n    @Override\n    public void onActivate ()",
    "    /** Refresh the active MIDI note-repeat service; the default input may be initialized later. */\n"
    "    private void refreshNoteRepeat ()\n"
    "    {\n"
    "        final INoteInput defaultNoteInput = this.surface.getMidiInput ().getDefaultNoteInput ();\n"
    "        this.noteRepeat = defaultNoteInput == null ? null : defaultNoteInput.getNoteRepeat ();\n"
    "    }\n\n\n"
    "    /** {@inheritDoc} */\n    @Override\n    public void onActivate ()",
    "NoteRepeatMode input refresh helper")
replace_once(note_repeat,
    "        super.onActivate ();\n\n        this.model.getGroove ().enableObservers (true);",
    "        super.onActivate ();\n\n        this.refreshNoteRepeat ();\n        this.model.getGroove ().enableObservers (true);",
    "NoteRepeatMode activation refresh")
replace_once(note_repeat,
    "        this.setTouchedKnob (index, isTouched);\n\n        if (isTouched && this.surface.isDeletePressed ())",
    "        this.setTouchedKnob (index, isTouched);\n"
    "        this.refreshNoteRepeat ();\n\n"
    "        if (isTouched && this.surface.isDeletePressed ())",
    "NoteRepeatMode knob-touch service refresh")
replace_once(note_repeat,
    "                    if (this.host.supports (Capability.NOTE_REPEAT_MODE))\n"
    "                        this.noteRepeat.setMode (ArpeggiatorMode.UP);",
    "                    if (this.noteRepeat != null && this.host.supports (Capability.NOTE_REPEAT_MODE))\n"
    "                        this.noteRepeat.setMode (ArpeggiatorMode.UP);",
    "NoteRepeatMode mode reset requires active input")
replace_once(note_repeat,
    "                    if (this.host.supports (Capability.NOTE_REPEAT_OCTAVES))\n"
    "                        this.noteRepeat.setOctaves (1);",
    "                    if (this.noteRepeat != null && this.host.supports (Capability.NOTE_REPEAT_OCTAVES))\n"
    "                        this.noteRepeat.setOctaves (1);",
    "NoteRepeatMode octave reset requires active input")
replace_once(note_repeat,
    "    public void onFirstRow (final int index, final ButtonEvent event)\n    {\n"
    "        if (event != ButtonEvent.UP || this.noteRepeat == null)",
    "    public void onFirstRow (final int index, final ButtonEvent event)\n    {\n"
    "        this.refreshNoteRepeat ();\n"
    "        if (event != ButtonEvent.UP)",
    "NoteRepeatMode first-row service refresh")
replace_once(note_repeat,
    "    public void onSecondRow (final int index, final ButtonEvent event)\n    {\n"
    "        if (event != ButtonEvent.UP || this.noteRepeat == null)",
    "    public void onSecondRow (final int index, final ButtonEvent event)\n    {\n"
    "        if (event != ButtonEvent.UP)",
    "NoteRepeatMode Groove control independent of MIDI input")
# Display rendering uses the cached optional service; resolve it on activation or input events, not every frame.
replace_once(note_repeat,
    "    public void updateDisplay2 (final IGraphicDisplay display)\n    {\n"
    "        if (this.noteRepeat == null)",
    "    public void updateDisplay2 (final IGraphicDisplay display)\n    {\n"
    "        if (this.noteRepeat == null)",
    "NoteRepeatMode graphic display uses cached optional service")
replace_once(note_repeat,
    "    public int getButtonColor (final ButtonID buttonID)\n"
    "    {\n"
    "        int index = this.isButtonRow (0, buttonID);\n"
    "        if (index >= 0)\n"
    "        {\n"
    "            final ColorManager colorManager = this.model.getColorManager ();",
    "    public int getButtonColor (final ButtonID buttonID)\n"
    "    {\n"
    "        int index = this.isButtonRow (0, buttonID);\n"
    "        if (index >= 0)\n"
    "        {\n"
    "            if (this.noteRepeat == null)\n"
    "                return super.getButtonColor (buttonID);\n\n"
    "            final ColorManager colorManager = this.model.getColorManager ();",
    "NoteRepeatMode per-action LED input guards")

# The text LCD remains available before Bitwig creates the optional Note Repeat service.
# Replace only the first occurrence (the text display); the graphic display returns
# immediately when the service is absent and can keep the upstream direct access.
note_repeat_source = note_repeat.read_text()
mode_getter = "            final ArpeggiatorMode mode = this.noteRepeat.getMode ();"
if mode_getter not in note_repeat_source:
    raise SystemExit("NoteRepeatMode: expected text-display mode getter")
note_repeat_source = note_repeat_source.replace(mode_getter,
    "            final ArpeggiatorMode mode = this.noteRepeat == null ? this.surface.getConfiguration ().getNoteRepeatMode () : this.noteRepeat.getMode ();", 1)
octave_getter = "            final int octaves = this.noteRepeat.getOctaves ();"
if octave_getter not in note_repeat_source:
    raise SystemExit("NoteRepeatMode: expected text-display octave getter")
note_repeat_source = note_repeat_source.replace(octave_getter,
    "            final int octaves = this.noteRepeat == null ? this.surface.getConfiguration ().getNoteRepeatOctave () : this.noteRepeat.getOctaves ();", 1)
note_repeat.write_text(note_repeat_source)

replace_once(note_repeat,
    "        return this.noteRepeat == null ? -1 : Resolution.getMatch (this.noteRepeat.getPeriod ());",
    "        return Resolution.getMatch (this.noteRepeat == null ? this.surface.getConfiguration ().getNoteRepeatPeriod ().getValue () : this.noteRepeat.getPeriod ());",
    "NoteRepeatMode period display uses stored configuration without MIDI input")
replace_once(note_repeat,
    "        return this.noteRepeat == null ? -1 : Resolution.getMatch (this.noteRepeat.getNoteLength ());",
    "        return Resolution.getMatch (this.noteRepeat == null ? this.surface.getConfiguration ().getNoteRepeatLength ().getValue () : this.noteRepeat.getNoteLength ());",
    "NoteRepeatMode length display uses stored configuration without MIDI input")

mode_value = "final int value = modeIndex * upperBound / (arpeggiatorModes.size () - 1);"
mode_value_replacement = (
    "final int modeDenominator = Math.max (1, arpeggiatorModes.size () - 1);\n"
    "            final int safeModeIndex = Math.max (0, Math.min (modeDenominator, modeIndex));\n"
    "            final int value = safeModeIndex * upperBound / modeDenominator;"
)
mode_source = note_repeat.read_text()
if mode_source.count(mode_value) != 2:
    raise SystemExit("NoteRepeatMode: expected two mode display scaling expressions")
note_repeat.write_text(mode_source.replace(mode_value, mode_value_replacement))

# Backport API-17-compatible Push 1 workflow improvements from DrivenByMoss 24.1:
# the track bank's volume parameters are exposed in Session/Marker modes,
# and the two unused Master-mode second-row buttons load/save the project.
session_mode = root / "src/main/java/de/mossgrabers/controller/ableton/push/mode/SessionMode.java"
replace_once(session_mode,
    "import de.mossgrabers.controller.ableton.push.mode.track.AbstractTrackMode;\n",
    "import de.mossgrabers.controller.ableton.push.mode.track.AbstractTrackMode;\n"
    "import de.mossgrabers.framework.parameterprovider.track.VolumeParameterProvider;\n",
    "SessionMode track-volume parameter provider")
replace_once(session_mode,
    "        this.rowDisplayMode = this.isPush2 ? RowDisplayMode.ALL : RowDisplayMode.UPPER;",
    "        this.rowDisplayMode = this.isPush2 ? RowDisplayMode.ALL : RowDisplayMode.UPPER;\n"
    "        this.setParameterProvider (new VolumeParameterProvider (model));",
    "SessionMode track-volume encoder binding")

marker_mode = root / "src/main/java/de/mossgrabers/controller/ableton/push/mode/MarkerMode.java"
replace_once(marker_mode,
    "import de.mossgrabers.framework.featuregroup.AbstractMode;\n",
    "import de.mossgrabers.framework.featuregroup.AbstractMode;\n"
    "import de.mossgrabers.framework.parameterprovider.track.VolumeParameterProvider;\n",
    "MarkerMode track-volume parameter provider")
replace_once(marker_mode,
    "        super (\"Marker\", surface, model, model.getMarkerBank ());",
    "        super (\"Marker\", surface, model, model.getMarkerBank ());\n"
    "        this.setParameterProvider (new VolumeParameterProvider (model));",
    "MarkerMode track-volume encoder binding")

master_mode = root / "src/main/java/de/mossgrabers/controller/ableton/push/mode/track/MasterMode.java"
replace_once(master_mode,
    "        this.setParameterProvider (new FixedParameterProvider (masterTrack.getVolumeParameter (), masterTrack.getPanParameter (), project.getCueVolumeParameter (), project.getCueMixParameter (), EmptyParameter.INSTANCE, EmptyParameter.INSTANCE, EmptyParameter.INSTANCE, EmptyParameter.INSTANCE));",
    "        final boolean hasCueVolumeCapability = this.model.getHost ().supports (Capability.CUE_VOLUME);\n"
    "        this.setParameterProvider (new FixedParameterProvider (masterTrack.getVolumeParameter (), masterTrack.getPanParameter (),\n"
    "            hasCueVolumeCapability ? project.getCueVolumeParameter () : EmptyParameter.INSTANCE,\n"
    "            hasCueVolumeCapability ? project.getCueMixParameter () : EmptyParameter.INSTANCE,\n"
    "            EmptyParameter.INSTANCE, EmptyParameter.INSTANCE, EmptyParameter.INSTANCE, EmptyParameter.INSTANCE));",
    "MasterMode cue parameter capability guard")
replace_once(master_mode,
    "        display.setCell (0, 6, \"Project:\");",
    "        display.setCell (0, 6, \"Load\").setCell (0, 7, \"Save\").setCell (1, 6, \"Project:\");",
    "Push 1 Master mode Load/Save labels")
replace_once(master_mode,
    "import de.mossgrabers.controller.ableton.push.controller.PushControlSurface;\n",
    "import de.mossgrabers.controller.ableton.push.controller.PushControlSurface;\n"
    "import de.mossgrabers.controller.ableton.push.controller.Push1Display;\n",
    "Push 1 Master mode display formatter import")
replace_once(master_mode,
    "        final boolean canEditCueVolume = this.model.getHost ().supports (Capability.CUE_VOLUME);",
    "        final boolean canEditCueVolume = this.model.getHost ().supports (Capability.CUE_VOLUME);\n"
    "        final int upperBound = this.model.getValueChanger ().getUpperBound ();",
    "Push 1 Master mode value display range")
replace_once(master_mode,
    "        display.setCell (2, 0, this.surface.getConfiguration ().isEnableVUMeters () ? master.getVu () : master.getVolume (), Format.FORMAT_VALUE);",
    "        display.setCell (2, 0, this.surface.getConfiguration ().isEnableVUMeters ()\n"
    "            ? Push1Display.formatValue (master.getVolume (), master.getVu (), upperBound)\n"
    "            : Push1Display.formatValue (master.getVolume (), upperBound));",
    "Push 1 Master mode volume/VU overlay")

replace_once(master_mode,
    "        display.setBlock (1, 2, \"Audio Engine\").setBlock (1, 3, this.model.getProject ().getName ());",
    "        display.setBlock (1, 2, \"Audio Engine\").setBlock (2, 3, this.model.getProject ().getName ());",
    "Push 1 Master mode project name placement")
replace_once(master_mode,
    "        display.addOptionElement (\"Project:\", \"\", false, this.model.getProject ().getName (), \"Previous\", false, false);\n"
    "        display.addOptionElement (\"\", \"\", false, \"\", \"Next\", false, false);",
    "        display.addOptionElement (\"Project:\", \"Load\", false, this.model.getProject ().getName (), \"Previous\", false, true);\n"
    "        display.addOptionElement (\"\", \"Save\", false, \"\", \"Next\", false, true);",
    "Push 1 Master mode graphical Load/Save labels")
replace_once(master_mode,
    "            if (this.isPush2 || index > 0)\n"
    "                return off;\n\n"
    "            final boolean muteState = this.surface.getConfiguration ().isMuteState ();\n"
    "            final IMasterTrack master = this.model.getMasterTrack ();\n"
    "            if (muteState)\n"
    "                return master.isMute () ? off : PushColorManager.PUSH1_COLOR2_YELLOW_HI;\n"
    "            return master.isSolo () ? PushColorManager.PUSH1_COLOR2_BLUE_HI : PushColorManager.PUSH1_COLOR2_GREY_LO;",
    "            if (this.isPush2)\n"
    "                return off;\n"
    "            switch (index)\n"
    "            {\n"
    "                case 0:\n"
    "                    final boolean muteState = this.surface.getConfiguration ().isMuteState ();\n"
    "                    final IMasterTrack master = this.model.getMasterTrack ();\n"
    "                    if (muteState)\n"
    "                        return master.isMute () ? off : PushColorManager.PUSH1_COLOR2_YELLOW_HI;\n"
    "                    return master.isSolo () ? PushColorManager.PUSH1_COLOR2_BLUE_HI : PushColorManager.PUSH1_COLOR2_GREY_LO;\n"
    "                case 6:\n"
    "                    return PushColorManager.PUSH1_COLOR_GREEN_HI;\n"
    "                case 7:\n"
    "                    return PushColorManager.PUSH1_COLOR_GREEN_LO;\n"
    "                default:\n"
    "                    return off;\n"
    "            }",
    "Push 1 Master mode Load/Save LED feedback")
replace_once(master_mode,
    "        if (event != ButtonEvent.DOWN || this.isPush2 || index > 0)\n"
    "            return;\n\n"
    "        final IMasterTrack master = this.model.getMasterTrack ();\n"
    "        if (this.surface.getConfiguration ().isMuteState ())\n"
    "            master.toggleMute ();\n"
    "        else\n"
    "            master.toggleSolo ();",
    "        if (event != ButtonEvent.DOWN || this.isPush2)\n"
    "            return;\n\n"
    "        switch (index)\n"
    "        {\n"
    "            case 0:\n"
    "                final IMasterTrack master = this.model.getMasterTrack ();\n"
    "                if (this.surface.getConfiguration ().isMuteState ())\n"
    "                    master.toggleMute ();\n"
    "                else\n"
    "                    master.toggleSolo ();\n"
    "                break;\n"
    "            case 6:\n"
    "                this.model.getProject ().load ();\n"
    "                break;\n"
    "            case 7:\n"
    "                this.model.getProject ().save ();\n"
    "                break;\n"
    "            default:\n"
    "                // Not used\n"
    "                break;\n"
    "        }",
    "Push 1 Master mode project Load/Save actions")


# Note Repeat period/length controls are stored in PushConfiguration and
# remain usable without a live MIDI note-input service.
replace_once(note_repeat,
    "final int sel = Resolution.change (Resolution.getMatch (this.noteRepeat.getPeriod ()), index == 1);",
    "final int sel = Resolution.change (Resolution.getMatch (configuration.getNoteRepeatPeriod ().getValue ()), index == 1);",
    "NoteRepeatMode period selection independent of MIDI input")
replace_once(note_repeat,
    "final int sel2 = Resolution.change (Resolution.getMatch (this.noteRepeat.getNoteLength ()), index == 3);",
    "final int sel2 = Resolution.change (Resolution.getMatch (configuration.getNoteRepeatLength ().getValue ()), index == 3);",
    "NoteRepeatMode length selection independent of MIDI input")
replace_once(note_repeat,
    "                if (this.host.supports (Capability.NOTE_REPEAT_LATCH))\n"
    "                    this.noteRepeat.toggleLatchActive ();",
    "                if (this.noteRepeat != null && this.host.supports (Capability.NOTE_REPEAT_LATCH))\n"
    "                    this.noteRepeat.toggleLatchActive ();",
    "NoteRepeatMode latch toggle requires active input")
replace_once(note_repeat,
    "                if (this.host.supports (Capability.NOTE_REPEAT_USE_PRESSURE_TO_VELOCITY))\n"
    "                    this.noteRepeat.toggleUsePressure ();",
    "                if (this.noteRepeat != null && this.host.supports (Capability.NOTE_REPEAT_USE_PRESSURE_TO_VELOCITY))\n"
    "                    this.noteRepeat.toggleUsePressure ();",
    "NoteRepeatMode pressure toggle requires active input")
replace_once(note_repeat,
    "                if (this.host.supports (Capability.NOTE_REPEAT_IS_FREE_RUNNING))\n"
    "                    this.noteRepeat.toggleIsFreeRunning ();",
    "                if (this.noteRepeat != null && this.host.supports (Capability.NOTE_REPEAT_IS_FREE_RUNNING))\n"
    "                    this.noteRepeat.toggleIsFreeRunning ();",
    "NoteRepeatMode sync toggle requires active input")
replace_once(note_repeat,
    "                if (this.host.supports (Capability.NOTE_REPEAT_SWING))\n"
    "                    this.noteRepeat.toggleShuffle ();",
    "                if (this.noteRepeat != null && this.host.supports (Capability.NOTE_REPEAT_SWING))\n"
    "                    this.noteRepeat.toggleShuffle ();",
    "NoteRepeatMode repeat shuffle toggle requires active input")
replace_once(note_repeat,
    "        if (this.host.supports (Capability.NOTE_REPEAT_LATCH))\n"
    "            display.setCell (3, 4, \" Latch\");\n\n"
    "        final int upperBound = this.model.getValueChanger ().getUpperBound ();\n"
    "        if (this.host.supports (Capability.NOTE_REPEAT_MODE))",
    "        if (this.host.supports (Capability.NOTE_REPEAT_LATCH))\n"
    "            display.setCell (3, 4, \" Latch\");\n\n"
    "        final int upperBound = this.model.getValueChanger ().getUpperBound ();\n"
    "        if (this.host.supports (Capability.NOTE_REPEAT_MODE) && this.noteRepeat != null)",
    "NoteRepeatMode mode display requires active input")
replace_once(note_repeat,
    "        if (this.host.supports (Capability.NOTE_REPEAT_OCTAVES))\n"
    "        {\n"
    "            final String bottomMenu = this.host.supports (Capability.NOTE_REPEAT_IS_FREE_RUNNING) ? \"  Sync\" : \"\";",
    "        if (this.noteRepeat == null)\n"
    "            display.setCell (0, 5, \"No MIDI\");\n\n"
    "        if (this.host.supports (Capability.NOTE_REPEAT_OCTAVES) && this.noteRepeat != null)\n"
    "        {\n"
    "            final String bottomMenu = this.host.supports (Capability.NOTE_REPEAT_IS_FREE_RUNNING) ? \"  Sync\" : \"\";",
    "NoteRepeatMode octave display requires active input")
replace_once(note_repeat,
    "                case 4:\n"
    "                    if (this.host.supports (Capability.NOTE_REPEAT_LATCH))\n"
    "                        return this.noteRepeat.isLatchActive () ? hiColor : onColor;",
    "                case 4:\n"
    "                    if (this.noteRepeat != null && this.host.supports (Capability.NOTE_REPEAT_LATCH))\n"
    "                        return this.noteRepeat.isLatchActive () ? hiColor : onColor;",
    "NoteRepeatMode latch LED requires active input")
replace_once(note_repeat,
    "                case 5:\n"
    "                    if (this.host.supports (Capability.NOTE_REPEAT_USE_PRESSURE_TO_VELOCITY))\n"
    "                        return this.noteRepeat.usePressure () ? hiColor : onColor;",
    "                case 5:\n"
    "                    if (this.noteRepeat != null && this.host.supports (Capability.NOTE_REPEAT_USE_PRESSURE_TO_VELOCITY))\n"
    "                        return this.noteRepeat.usePressure () ? hiColor : onColor;",
    "NoteRepeatMode pressure LED requires active input")
replace_once(note_repeat,
    "                case 6:\n"
    "                    if (this.host.supports (Capability.NOTE_REPEAT_IS_FREE_RUNNING))\n"
    "                        return !this.noteRepeat.isFreeRunning () ? hiColor : onColor;",
    "                case 6:\n"
    "                    if (this.noteRepeat != null && this.host.supports (Capability.NOTE_REPEAT_IS_FREE_RUNNING))\n"
    "                        return !this.noteRepeat.isFreeRunning () ? hiColor : onColor;",
    "NoteRepeatMode sync LED requires active input")
replace_once(note_repeat,
    "                case 7:\n"
    "                    if (this.host.supports (Capability.NOTE_REPEAT_SWING))\n"
    "                        return this.noteRepeat.isShuffle () ? hiColor : onColor;",
    "                case 7:\n"
    "                    if (this.noteRepeat != null && this.host.supports (Capability.NOTE_REPEAT_SWING))\n"
    "                        return this.noteRepeat.isShuffle () ? hiColor : onColor;",
    "NoteRepeatMode repeat shuffle LED requires active input")

# Keep sequencer editing within the physical 8x8 MIDI pad matrix.
sequencer = root / "src/main/java/de/mossgrabers/framework/view/sequencer/AbstractSequencerView.java"
replace_once(sequencer,
    "        final IStepInfo stepInfo = clip.getStep (notePosition);\n"
    "        if (stepInfo.getState () == StepState.OFF)\n"
    "            clip.toggleStep (notePosition, velocity);",
    "        IStepInfo stepInfo = clip.getStep (notePosition);\n"
    "        if (stepInfo == null)\n"
    "            return;\n"
    "        if (stepInfo.getState () == StepState.OFF)\n"
    "        {\n"
    "            clip.toggleStep (notePosition, velocity);\n"
    "            stepInfo = clip.getStep (notePosition);\n"
    "            if (stepInfo == null)\n"
    "                return;\n"
    "        }",
    "Sequencer repeat operator refreshes step state after note creation")

for relative in (
    "src/main/java/de/mossgrabers/controller/ableton/push/view/SequencerView.java",
    "src/main/java/de/mossgrabers/controller/ableton/push/view/PolySequencerView.java",
):
    source_file = root / relative
    source = source_file.read_text ()
    # Project-owned sequencer engines validate their own Push pad indices.
    # Keep this assembly patch idempotent when an override already owns that guard.
    if ("Push1PadGrid.indexForNote (note)" in source
            or "this.engine.isHardwarePadIndex (index)" in source
            or "if (index < 0 || index >= 64)" in source):
        continue
    replace_once(source_file,
        "        final int index = note - 36;\n"
        "        this.surface.getButton (ButtonID.get (ButtonID.PAD1, index)).setConsumed ();",
        "        final int index = note - 36;\n"
        "        if (index < 0 || index >= 64)\n"
        "            return;\n"
        "        this.surface.getButton (ButtonID.get (ButtonID.PAD1, index)).setConsumed ();",
        relative + " long-press pad bounds")

for relative in (
    "src/main/java/de/mossgrabers/controller/ableton/push/view/Drum4View.java",
    "src/main/java/de/mossgrabers/controller/ableton/push/view/Drum8View.java",
):
    source_file = root / relative
    replace_once(source_file,
        "        final int index = note - DRUM_START_KEY;\n"
        "        this.surface.getButton (ButtonID.get (ButtonID.PAD1, index)).setConsumed ();",
        "        final int index = note - DRUM_START_KEY;\n"
        "        if (index < 0 || index >= 64)\n"
        "            return;\n"
        "        this.surface.getButton (ButtonID.get (ButtonID.PAD1, index)).setConsumed ();",
        relative + " long-press pad bounds")

# The standard Loop Selector view also receives MIDI long-press callbacks;
# validate the physical 8x8 pad index before looking up a hardware button.
drum_view = root / "src/main/java/de/mossgrabers/controller/ableton/push/view/DrumView.java"
replace_once(drum_view,
    "        final int index = note - DRUM_START_KEY;\n"
    "        this.surface.getButton (ButtonID.get (ButtonID.PAD1, index)).setConsumed ();",
    "        final int index = note - DRUM_START_KEY;\n"
    "        if (index < 0 || index >= 64)\n"
    "            return;\n"
    "        this.surface.getButton (ButtonID.get (ButtonID.PAD1, index)).setConsumed ();",
    "DrumView long-press 8x8 pad bounds")

# Drum4/Drum8 share AbstractDrumLaneView: reject malformed physical pad notes
# before deriving a lane, reading button velocity or mutating the note clip.
drum_lane_view = root / "src/main/java/de/mossgrabers/framework/view/sequencer/AbstractDrumLaneView.java"
replace_once(drum_lane_view,
    "        if (!this.isActive ())\n"
    "            return;\n\n"
    "        final int index = note - DRUM_START_KEY;",
    "        if (this.surface.getViewManager ().getActive () != this)\n"
    "            return;\n\n"
    "        final int index = note - DRUM_START_KEY;",
    "Drum4/Drum8 active-view input isolation")
replace_once(drum_lane_view,
    "        final int index = note - DRUM_START_KEY;\n"
    "        final int x = index % this.numColumns;",
    "        final int index = note - DRUM_START_KEY;\n"
    "        if (index < 0 || index >= this.numColumns * this.allRows || velocity < 0 || velocity > 127)\n"
    "            return;\n"
    "        final int x = index % this.numColumns;",
    "Drum4/Drum8 incoming grid-note bounds")

drum64 = root / "src/main/java/de/mossgrabers/framework/view/AbstractDrum64View.java"
replace_once(drum64,
    "        final int index = note - 36;\n"
    "        final int x = index % this.columns;",
    "        final int index = note - 36;\n"
    "        if (index < 0 || index >= this.columns * this.rows || velocity < 0 || velocity > 127)\n"
    "            return;\n"
    "        final int x = index % this.columns;",
    "Drum64View incoming grid-note bounds")
replace_once(drum64,
    "        this.pressedKeys[this.offsetY + this.selectedPad] = velocity;",
    "        final int pressedNote = this.offsetY + this.selectedPad;\n"
    "        if (pressedNote >= 0 && pressedNote < this.pressedKeys.length)\n"
    "            this.pressedKeys[pressedNote] = velocity;",
    "Drum64View pressed-note array bounds")
replace_once(drum64,
    "        if (this.pressedKeys[this.offsetY + index] > 0)\n"
    "            return isRecording ? AbstractDrumView.COLOR_PAD_RECORD : AbstractDrumView.COLOR_PAD_PLAY;",
    "        final int note = this.offsetY + index;\n"
    "        if (note >= 0 && note < this.pressedKeys.length && this.pressedKeys[note] > 0)\n"
    "            return isRecording ? AbstractDrumView.COLOR_PAD_RECORD : AbstractDrumView.COLOR_PAD_PLAY;",
    "Drum64View LED lookup bounds")
replace_once(drum64,
    "        final int s = DRUM_START_KEY + this.drumOctave * 64;",
    "        final int s = this.offsetY;",
    "Drum64View LCD range follows the actual 16-pad bank scroll step")

# Keep the upstream Raindrops view registered and available to the Push 1 Note menu.
setup = root / "src/main/java/de/mossgrabers/controller/ableton/push/PushControllerSetup.java"

# Register and compile only the Push 1 extension entry point and text display.
(root / "src/main/java/de/mossgrabers/bitwig/controller/ableton/push/Push2ControllerExtensionDefinition.java").unlink(missing_ok=True)
(root / "src/main/java/de/mossgrabers/controller/ableton/push/controller/Push2Display.java").unlink(missing_ok=True)
(root / "src/main/java/de/mossgrabers/controller/ableton/push/controller/PushUsbDisplay.java").unlink(missing_ok=True)

# Upstream AbstractDrumView had an accidental compile-time dependency on Maschine.
# Resolve its two velocity-pad colors via the active controller's color manager.
drum_view = root / "src/main/java/de/mossgrabers/framework/view/sequencer/AbstractDrumView.java"
replace_once(drum_view,
    "    public void onGridNote (final int note, final int velocity)\n"
    "    {\n"
    "        if (!this.model.canSelectedTrackHoldNotes ())\n"
    "            return;\n\n"
    "        final int index = note - DRUM_START_KEY;",
    "    public void onGridNote (final int note, final int velocity)\n"
    "    {\n"
    "        if (this.surface.getViewManager ().getActive () != this || !this.model.canSelectedTrackHoldNotes ())\n"
    "            return;\n\n"
    "        final int index = note - DRUM_START_KEY;\n"
    "        if (index < 0 || index >= GRID_COLUMNS * this.allRows || velocity < 0 || velocity > 127)\n"
    "            return;",
    "Drum hybrid incoming grid-note bounds")
replace_once(drum_view,
    "    @Override\n"
    "    public void onDeactivate ()\n",
    "    public void cancelLoopGesture ()\n"
    "    {\n"
    "        this.loopPadPressed = -1;\n"
    "    }\n\n"
    "    @Override\n"
    "    public void onDeactivate ()\n",
    "Drum loop gesture cancellation API")
source = drum_view.read_text()
maschine_import = "import de.mossgrabers.controller.ni.maschine.core.MaschineColorManager;\n"
if source.count(maschine_import) != 1:
    raise SystemExit("AbstractDrumView: unexpected MaschineColorManager import state")
source = source.replace(maschine_import, "", 1)
accent_palette = (
    "            // Evenly stepped Push 1 hardware colors from red through orange and yellow to green.\n"
    "            final int [] accentPalette = new int [] { 72, 120, 60, 84, 9, 96, 126, 124, 13, 74, 85, 98, 75, 17, 122, 87 };\n"
    "            int selectedVelocityPad = 15 - this.configuration.getFixedAccentValue () / 8;\n"
    "            final int selY = selectedVelocityPad / 4;\n"
    "            final int selX = selectedVelocityPad % 4;\n"
    "            selectedVelocityPad = selY * 4 + 3 - selX;\n"
    "            final IPadGrid padGrid = this.surface.getPadGrid ();"
)
draw_pages_start = source.index("protected void drawPages")
accent_start = source.index("        if (isAccentActive)", draw_pages_start)
accent_end = source.index("\n        final int step = clip.getCurrentStep ();", accent_start)
accent_source = source[accent_start:accent_end]
if accent_source.count("MaschineColorManager.COLOR_GREEN") != 1 or accent_source.count("MaschineColorManager.COLOR_LIME_LO") != 1:
    raise SystemExit("AbstractDrumView: unexpected Accent color expressions")
selected_velocity_logic = (
    "            int selectedVelocityPad = 15 - this.configuration.getFixedAccentValue () / 8;\n"
    "            final int selY = selectedVelocityPad / 4;\n"
    "            final int selX = selectedVelocityPad % 4;\n"
    "            selectedVelocityPad = selY * 4 + 3 - selX;\n\n"
)
if accent_source.count(selected_velocity_logic) != 1:
    raise SystemExit("AbstractDrumView: expected one selected-velocity highlight calculation")
accent_source = accent_source.replace(selected_velocity_logic, "", 1)
accent_source = accent_source.replace(
    "            final IPadGrid padGrid = this.surface.getPadGrid ();",
    accent_palette,
    1,
)
accent_source = accent_source.replace(
    "padGrid.lightEx (x, y, pad == selectedVelocityPad ? MaschineColorManager.COLOR_GREEN : MaschineColorManager.COLOR_LIME_LO);",
    "padGrid.lightEx (x, y, pad == selectedVelocityPad ? 3 : accentPalette[(3 - pad / 4) * 4 + pad % 4]);",
    1,
)
source = source[:accent_start] + accent_source + source[accent_end:]
drum_view.write_text(source)

# Apply these post-transform patches after writing the in-memory Accent palette
# edits above; applying replace_once before write_text would be overwritten.
# An Accent toggle can interrupt a held loop-page pad. Discard that
# incomplete gesture when the loop area is temporarily used for velocity.
replace_once(drum_view,
    "        if (isAccentActive)\n"
    "        {\n"
    "            if (velocity == 0)\n",
    "        if (isAccentActive)\n"
    "        {\n"
    "            this.loopPadPressed = -1;\n"
    "            if (velocity == 0)\n",
    "Drum Accent transition clears interrupted loop gesture")

# With no clip, Bitwig reports currentStep=-1. Java integer division would
# turn -1/32 into page zero and falsely paint the first Drum page as playing.
replace_once(drum_view,
    "        final int currentPage = step / this.sequencerSteps;",
    "        final int currentPage = step < 0 ? -1 : step / this.sequencerSteps;",
    "Drum page indicator handles absent playhead")

# Accent is a second use of the Drum loop-page row. Cancel an in-flight
# page gesture as soon as the Accent button is pressed, even if Accent is
# toggled back off before the page pad is released.
accent_command = root / "src/main/java/de/mossgrabers/controller/ableton/push/command/trigger/AccentCommand.java"
replace_once(accent_command,
    "import de.mossgrabers.framework.utils.ButtonEvent;\n",
    "import de.mossgrabers.framework.utils.ButtonEvent;\n"
    "import de.mossgrabers.framework.view.sequencer.AbstractDrumView;\n",
    "Accent command Drum gesture import")
replace_once(accent_command,
    "            case DOWN:\n"
    "                this.quitAccentMode = false;\n"
    "                break;",
    "            case DOWN:\n"
    "                this.quitAccentMode = false;\n"
    "                if (this.surface.getViewManager ().getActive () instanceof AbstractDrumView)\n"
    "                    ((AbstractDrumView) this.surface.getViewManager ().getActive ()).cancelLoopGesture ();\n"
    "                break;",
    "AccentCommand cancels interrupted Drum loop gesture")

# The hybrid Drum view uses a 32-step page and the same fractional note
# resolutions as the classic sequencer. Keep its loop boundaries in Bitwig
# quarter-note beats too; the upstream int helper truncates triplet pages.
replace_once(drum_view,
    "            final int lengthOfOnePad = this.getLengthOfOnePage (this.sequencerSteps);\n"
    "\n"
    "            // Set a new loop between the 2 selected pads\n"
    "            final int newStart = start * lengthOfOnePad;\n"
    "            clip.setLoopStart (newStart);\n"
    "            clip.setLoopLength ((end - start) * lengthOfOnePad);\n"
    "            clip.setPlayRange (newStart, (double) end * lengthOfOnePad);",
    "            final double pageLength = de.mossgrabers.controller.ableton.push.engine.sequencer.Push1RhythmicMath.pageLengthInBeats (this.sequencerSteps, this.getResolutionIndex ());\n"
    "            \n"
    "            // Set a new loop between the 2 selected pads.\n"
    "            final double newStart = start * pageLength;\n"
    "            clip.setLoopStart (newStart);\n"
    "            clip.setLoopLength ((end - start) * pageLength);\n"
    "            clip.setPlayRange (newStart, (double) end * pageLength);",
    "Drum hybrid fractional loop sizing")

replace_once(drum_view,
    "        final int step = clip.getCurrentStep ();\n"
    "        final int lengthOfOnePad = this.getLengthOfOnePage (this.sequencerSteps);\n"
    "        final double loopStart = clip.getLoopStart ();\n"
    "        final int loopStartPad = (int) Math.ceil (loopStart / lengthOfOnePad);\n"
    "        final int loopEndPad = (int) Math.ceil ((loopStart + clip.getLoopLength ()) / lengthOfOnePad);",
    "        final int step = clip.doesExist () ? clip.getCurrentStep () : -1;\n"
    "        final double pageLength = de.mossgrabers.controller.ableton.push.engine.sequencer.Push1RhythmicMath.pageLengthInBeats (this.sequencerSteps, this.getResolutionIndex ());\n"
    "        final double loopStart = clip.getLoopStart ();\n"
    "        final double loopEnd = loopStart + clip.getLoopLength ();\n"
    "        final int loopStartPad;\n"
    "        final int loopEndPad;\n"
    "        if (!Double.isFinite (loopStart) || !Double.isFinite (loopEnd) || loopStart < 0 || loopEnd < loopStart)\n"
    "        {\n"
    "            loopStartPad = 0;\n"
    "            loopEndPad = 0;\n"
    "        }\n"
    "        else\n"
    "        {\n"
    "            loopStartPad = de.mossgrabers.controller.ableton.push.engine.sequencer.Push1RhythmicMath.firstPageIntersectingLoop (loopStart, pageLength);\n"
    "            loopEndPad = de.mossgrabers.controller.ableton.push.engine.sequencer.Push1RhythmicMath.exclusiveLoopEndPage (loopEnd, pageLength);\n"
    "        }",
    "Drum hybrid fractional page indicators")

# Remove the Push 2 display branch entirely; Push 1 always uses its 2xLCD display.
setup = root / "src/main/java/de/mossgrabers/controller/ableton/push/PushControllerSetup.java"
source = setup.read_text()
push2_import = "import de.mossgrabers.controller.ableton.push.controller.Push2Display;\n"
if source.count(push2_import) != 1:
    raise SystemExit("PushControllerSetup: expected Push2Display import was not found")
source = source.replace(push2_import, "", 1)
old_display = (
    "        if (this.isPush2)\n"
    "            surface.addGraphicsDisplay (new Push2Display (this.host, this.valueChanger.getUpperBound (), this.configuration));\n"
    "        else\n"
    "            surface.addTextDisplay (new Push1Display (this.host, this.valueChanger.getUpperBound (), output, this.configuration));"
)
new_display = "        surface.addTextDisplay (new Push1Display (this.host, this.valueChanger.getUpperBound (), output, this.configuration));"
if source.count(old_display) != 1:
    raise SystemExit("PushControllerSetup: expected Push 1/Push 2 display branch was not found")
setup.write_text(source.replace(old_display, new_display, 1))
setup_source = setup.read_text()
for obsolete in ("private final boolean isPush2;", "* @param isPush2 True if Push 2"):
    if setup_source.count(obsolete) != 1:
        raise SystemExit(f"PushControllerSetup: expected one obsolete declaration: {obsolete}")
    setup_source = setup_source.replace(obsolete, "", 1)
old_signature = "public PushControllerSetup (final IHost host, final ISetupFactory factory, final ISettingsUI globalSettings, final ISettingsUI documentSettings, final boolean isPush2)"
new_signature = "public PushControllerSetup (final IHost host, final ISetupFactory factory, final ISettingsUI globalSettings, final ISettingsUI documentSettings)"
if setup_source.count(old_signature) != 1:
    raise SystemExit("PushControllerSetup: expected dual-generation constructor was not found")
setup_source = setup_source.replace(old_signature, new_signature, 1)
if setup_source.count("this.isPush2 = isPush2;") != 1:
    raise SystemExit("PushControllerSetup: expected Push 2 field assignment was not found")
setup_source = setup_source.replace("this.isPush2 = isPush2;", "", 1)
setup_source = setup_source.replace("new PushColorManager (isPush2)", "new PushColorManager (false)", 1)
setup_source = setup_source.replace("new PushConfiguration (host, this.valueChanger, factory.getArpeggiatorModes (), isPush2)", "new PushConfiguration (host, this.valueChanger, factory.getArpeggiatorModes (), false)", 1)
old_config_check = "this.configuration.isPush2 ()"
if setup_source.count(old_config_check) != 1:
    raise SystemExit("PushControllerSetup: expected configuration Push 2 check was not found")
setup_source = setup_source.replace(old_config_check, "false", 1)
setup_source = setup_source.replace("this.isPush2", "false")
setup_source = setup_source.replace("isPush2", "false")
setup_source = setup_source.replace("Push 1 and Push 2 controllers", "Push 1 controller")
setup_source = setup_source.replace("Redraw the Push 2 display.", "Redraw the Push 1 display.")
setup_source = setup_source.replace("Push 2", "Push 1")
if "isPush2" in setup_source or "Push2Display" in setup_source or "Push 2" in setup_source:
    raise SystemExit("PushControllerSetup still contains Push 2 runtime references")
setup.write_text(setup_source)

# Map the physical Push 1 Page Left/Right CC controls to their Ableton In/Out
# roles in Device and Browser modes. Preserve their established Session and
# sequencer page behavior in all other contexts.
replace_once(setup,
    'this.addButton (ButtonID.PAGE_LEFT, "Page Left"',
    'this.addButton (ButtonID.PAGE_LEFT, "In"',
    "Push 1 In button label")
replace_once(setup,
    'this.addButton (ButtonID.PAGE_RIGHT, "Page Right"',
    'this.addButton (ButtonID.PAGE_RIGHT, "Out"',
    "Push 1 Out button label")
replace_once(setup,
    """PushControlSurface.PUSH_BUTTON_DEVICE_LEFT, () -> {

            if (viewManager.isActive (Views.SESSION))""",
    """PushControlSurface.PUSH_BUTTON_DEVICE_LEFT, () -> {

            final IMode activeMode = modeManager.getActive ();
            if (modeManager.isActive (Modes.BROWSER))
                return PageLeftCommand.hasNextBrowserColumn (this.model.getBrowser (), surface.getConfiguration ().getBrowserDisplayFilter ());
            if (modeManager.isActive (Modes.DEVICE_CHAINS))
                return false;
            if (modeManager.isActive (Modes.DEVICE_PARAMS) && activeMode instanceof final DeviceParamsMode deviceParamsMode)
                return deviceParamsMode.isShowDevices () ? deviceParamsMode.hasNextItem () : deviceParamsMode.hasNextItemPage ();
            if (Modes.isDeviceMode (modeManager.getActiveID ()) && activeMode != null)
                return activeMode.hasNextItemPage ();
            if (viewManager.isActive (Views.SESSION))""",
    "Push 1 Out button LED state")
replace_once(setup,
    """PushControlSurface.PUSH_BUTTON_DEVICE_RIGHT, () -> {

            if (viewManager.isActive (Views.SESSION))""",
    """PushControlSurface.PUSH_BUTTON_DEVICE_RIGHT, () -> {

            final IMode activeMode = modeManager.getActive ();
            if (modeManager.isActive (Modes.BROWSER))
                return PageLeftCommand.hasPreviousBrowserColumn (this.model.getBrowser (), surface.getConfiguration ().getBrowserDisplayFilter ());
            if (modeManager.isActive (Modes.DEVICE_CHAINS))
                return false;
            if (modeManager.isActive (Modes.DEVICE_PARAMS) && activeMode instanceof final DeviceParamsMode deviceParamsMode)
                return deviceParamsMode.isShowDevices () ? deviceParamsMode.hasPreviousItem () : deviceParamsMode.hasPreviousItemPage ();
            if (Modes.isDeviceMode (modeManager.getActiveID ()) && activeMode != null)
                return activeMode.hasPreviousItemPage ();
            if (viewManager.isActive (Views.SESSION))""",
    "Push 1 In button LED state")

# DeviceBrowserMode remains the pinned upstream state machine. Only the
# defensive Bitwig empty-bank guards below are applied; no project-owned
# filter-column navigation state or methods are injected into Browser mode.
browser_mode = root / "src/main/java/de/mossgrabers/controller/ableton/push/mode/device/DeviceBrowserMode.java"

# Bitwig's Browser banks can temporarily expose fewer than sixteen items while
# filters/results refresh. The upstream Ableton renderer indexes a fixed 4x4
# page, so bound every access against the current API bank before reading it.
replace_once(browser_mode,
    """                final IBrowserColumnItem [] items = browser.getFilterColumn (this.filterColumn).getItems ();
                for (int i = 0; i < 16; i++)
                {
                    String text = (items[i].isSelected () ? Push1Display.SELECT_ARROW : " ") + StringUtils.shortenAndFixASCII (items[i].getName (), 18) + "                ";
                    if (!items[i].getName ().isEmpty ())
                    {
                        final String hitStr = "(" + items[i].getHitCount () + ")";
                        text = text.substring (0, 17 - hitStr.length ()) + hitStr;
                    }
                    display.setBlock (i % 4, i / 4, text);
                }
""",
    """                final IBrowserColumn selectedColumn = browser.getFilterColumn (this.filterColumn);
                final IBrowserColumnItem [] items = selectedColumn == null ? null : selectedColumn.getItems ();
                for (int i = 0; i < 16; i++)
                {
                    if (items == null || i >= items.length || items[i] == null || !items[i].doesExist ())
                    {
                        display.setBlock (i % 4, i / 4, "");
                        continue;
                    }
                    final String itemName = items[i].getName ();
                    String text = (items[i].isSelected () ? Push1Display.SELECT_ARROW : " ") + StringUtils.shortenAndFixASCII (itemName, 18) + "                ";
                    if (itemName != null && !itemName.isEmpty ())
                    {
                        final String hitStr = "(" + items[i].getHitCount () + ")";
                        text = text.substring (0, 17 - hitStr.length ()) + hitStr;
                    }
                    display.setBlock (i % 4, i / 4, text);
                }
""",
    "Push 1 Browser text filter item bounds")
replace_once(browser_mode,
    """                final IBrowserColumnItem [] item = browser.getFilterColumn (this.filterColumn).getItems ();
                for (int i = 0; i < 8; i++)
                {
                    final String [] items = new String [6];
                    final boolean [] selected = new boolean [6];
                    for (int itemIndex = 0; itemIndex < 6; itemIndex++)
                    {
                        final int pos = i * 6 + itemIndex;
                        final String hitText = " (" + item[pos].getHitCount () + ")";
                        String text = item[pos].getName (12 - hitText.length ());
                        if (!text.isEmpty ())
                            text = text + hitText;
                        items[itemIndex] = text;
                        selected[itemIndex] = item[pos].isSelected ();
                    }
                    display.addListElement (items, selected);
                }
""",
    """                final IBrowserColumn selectedColumn = browser.getFilterColumn (this.filterColumn);
                final IBrowserColumnItem [] item = selectedColumn == null ? null : selectedColumn.getItems ();
                for (int i = 0; i < 8; i++)
                {
                    final String [] items = new String [6];
                    final boolean [] selected = new boolean [6];
                    for (int itemIndex = 0; itemIndex < 6; itemIndex++)
                    {
                        final int pos = i * 6 + itemIndex;
                        if (item == null || pos >= item.length || item[pos] == null || !item[pos].doesExist ())
                        {
                            items[itemIndex] = "";
                            selected[itemIndex] = false;
                            continue;
                        }
                        final String hitText = " (" + item[pos].getHitCount () + ")";
                        String text = item[pos].getName (12 - hitText.length ());
                        if (!text.isEmpty ())
                            text = text + hitText;
                        items[itemIndex] = text;
                        selected[itemIndex] = item[pos].isSelected ();
                    }
                    display.addListElement (items, selected);
                }
""",
    "Push 1 Browser graphic filter item bounds")

replace_once(browser_mode,
    """if (!results[0].doesExist ())
                {
                    display.clear ().setBlock (1, 1, "       No results").setBlock (1, 2, "available...").allDone ();
                    return;
                }""",
    """if (results == null || results.length == 0 || results[0] == null || !results[0].doesExist ())
                {
                    display.clear ().setBlock (1, 1, "       No results").setBlock (1, 2, "available...").allDone ();
                    return;
                }""",
    "Push 1 Browser text empty result guard")
replace_once(browser_mode,
    """if (!results[0].doesExist ())
                {
                    for (int i = 0; i < 8; i++)
                        display.addOptionElement (i == 3 ? "No results available..." : "", "", false, "", "", false, false);
                    return;
                }""",
    """if (results == null || results.length == 0 || results[0] == null || !results[0].doesExist ())
                {
                    for (int i = 0; i < 8; i++)
                        display.addOptionElement (i == 3 ? "No results available..." : "", "", false, "", "", false, false);
                    return;
                }""",
    "Push 1 Browser graphic empty result guard")
replace_once(browser_mode,
    "if (i < results.length)\n                        display.setBlock",
    "if (i < results.length && results[i] != null && results[i].doesExist ())\n                        display.setBlock",
    "Push 1 Browser text result item guard")
replace_once(browser_mode,
    "items[item] = pos < results.length ? results[pos].getName (14) : \"\";\n                        selected[item] = pos < results.length && results[pos].isSelected ();",
    "items[item] = pos < results.length && results[pos] != null && results[pos].doesExist () ? results[pos].getName (14) : \"\";\n                        selected[item] = pos < results.length && results[pos] != null && results[pos].doesExist () && results[pos].isSelected ();",
    "Push 1 Browser graphic result item guard")

# DeviceParamsMode remains byte-for-byte on the pinned upstream implementation.
# The Push 1 In/Out command adapter calls its existing item/page methods.
# Never inject a second DeviceParamsMode navigation implementation.

# Keep the physical Push 1 New button on its native dedicated binding, while
# stopping the cursor track's current clip before preparing its next note clip.
replace_once(setup,
    "import de.mossgrabers.framework.command.trigger.clip.NewCommand;\n",
    "import de.mossgrabers.controller.ableton.push.command.trigger.PushNewCommand;\n",
    "Push 1 New command import")
replace_once(setup,
    "new NewCommand<> (this.model, surface)",
    "new PushNewCommand (this.model, surface)",
    "Push 1 New command binding")

# Define the Push 1 identity without advertising MIDI auto-detection pairs.
# Bitwig otherwise creates a second controller instance on the Live Port when
# the user has already configured the User Port manually. MIDI remains fully
# available through the normal controller port selectors.
definition = root / "src/main/java/de/mossgrabers/controller/ableton/push/PushControllerDefinition.java"
definition.write_text("""// Written by Jürgen Moßgraber - mossgrabers.de
// (c) 2017-2023
// Licensed under LGPLv3 - http://www.gnu.org/licenses/lgpl-3.0.txt

package de.mossgrabers.controller.ableton.push;

import de.mossgrabers.framework.controller.DefaultControllerDefinition;
import de.mossgrabers.framework.usb.UsbMatcher;

import java.util.UUID;


/** Push 1 MIDI definition; ports are selected manually in Bitwig. */
public class PushControllerDefinition extends DefaultControllerDefinition
{
    private static final UUID EXTENSION_ID_MK_I = UUID.fromString ("DB830BE9-77B3-46F5-8F97-744901A94B56");

    public PushControllerDefinition ()
    {
        super (EXTENSION_ID_MK_I, "Push 1", "Ableton", 1, 1);
    }

    @Override
    public UsbMatcher claimUSBDevice ()
    {
        return null;
    }
}
""")

push1_definition = root / "src/main/java/de/mossgrabers/bitwig/controller/ableton/push/Push1ControllerExtensionDefinition.java"
source = push1_definition.read_text()
if source.count("new PushControllerDefinition ()") != 1:
    raise SystemExit("Push1ControllerExtensionDefinition: expected no-argument Push 1 definition constructor was not found")
old_setup = "new PushControllerSetup (new HostImpl (host), new BitwigSetupFactory (host), new SettingsUIImpl (host, host.getPreferences ()), new SettingsUIImpl (host, host.getDocumentState ()), false)"
new_setup = "new PushControllerSetup (new HostImpl (host), new BitwigSetupFactory (host), new SettingsUIImpl (host, host.getPreferences ()), new SettingsUIImpl (host, host.getDocumentState ()))"
if source.count(old_setup) != 1:
    raise SystemExit("Push1ControllerExtensionDefinition: expected PushControllerSetup constructor was not found")
push1_definition.write_text(source.replace(old_setup, new_setup, 1))


# HostImpl still implements the shared IHost contract. Keep its USB methods but disable
# USB-HID access: Push 1 is MIDI-only and this removes unrelated HID controller libraries.
host = root / "src/main/java/de/mossgrabers/bitwig/framework/daw/HostImpl.java"
source = host.read_text()
for unwanted in (
    "import de.mossgrabers.bitwig.framework.usb.UsbDeviceImpl;\n",
    "import com.bitwig.extension.controller.api.HardwareDevice;\n",
    "import com.bitwig.extension.controller.api.UsbDevice;\n",
):
    if source.count(unwanted) != 1:
        raise SystemExit(f"HostImpl: expected one import to remove: {unwanted.strip()}")
    source = source.replace(unwanted, "", 1)
field = "    private final List<IUsbDevice> usbDevices = new ArrayList<> ();\n"
if source.count(field) != 1:
    raise SystemExit("HostImpl: USB device tracking field was not found")
source = source.replace(field, "", 1)
old_get = """    public IUsbDevice getUsbDevice (final int index) throws UsbException
    {
        try
        {
            final HardwareDevice hardwareDevice = this.host.hardwareDevice (index);
            final UsbDeviceImpl usbDevice = new UsbDeviceImpl (this, (UsbDevice) hardwareDevice);
            this.usbDevices.add (usbDevice);
            return usbDevice;
        }
        catch (final RuntimeException ex)
        {
            throw new UsbException ("Could not lookup or open the device.", ex);
        }
    }"""
new_get = """    public IUsbDevice getUsbDevice (final int index) throws UsbException
    {
        throw new UsbException ("PUSHdriver supports the MIDI-only Ableton Push 1; USB-HID access is disabled.");
    }"""
if source.count(old_get) != 1:
    raise SystemExit("HostImpl: expected USB device implementation was not found")
source = source.replace(old_get, new_get, 1)
old_release = """    public void releaseUsbDevices ()
    {
        for (final IUsbDevice usbDevice: this.usbDevices)
            usbDevice.release ();
        this.usbDevices.clear ();
    }"""
new_release = """    public void releaseUsbDevices ()
    {
        // Push 1 has no USB-HID display or control endpoint.
    }"""
if source.count(old_release) != 1:
    raise SystemExit("HostImpl: expected USB release implementation was not found")
source = source.replace(old_release, new_release, 1)
host.write_text(source)

(resources / "com.bitwig.extension.ExtensionDefinition").write_text(
    "de.mossgrabers.bitwig.controller.ableton.push.Push1ControllerExtensionDefinition\n"
)

(root / "src/assembly").mkdir(parents=True, exist_ok=True)
shutil.copy2(root / "build/assembly/dep.xml", root / "src/assembly/dep.xml")
shutil.copytree(upstream / "maven-local-repository", root / "maven-local-repository")

# The Maven project and Bitwig assembly descriptor are PUSHdriver-owned inputs.
# Never regenerate or overwrite them from the DrivenByMoss source snapshot.
pom = root / "pom.xml"
if not pom.is_file():
    raise SystemExit("PUSHdriver-owned pom.xml is missing")
pom_text = pom.read_text(encoding="utf-8")
for required in (
    "<groupId>io.pushdriver</groupId>",
    "<artifactId>PUSHdriver</artifactId>",
    "<version>19.2.2</version>",
    "<artifactId>extension-api</artifactId>",
    "<version>17</version>",
):
    if required not in pom_text:
        raise SystemExit(f"PUSHdriver-owned Maven descriptor is missing {required}")
for forbidden in (
    "<artifactId>DrivenByMoss</artifactId>",
    "<artifactId>jamepad</artifactId>",
    "<artifactId>purejavahidapi</artifactId>",
    "<artifactId>jna</artifactId>",
    "<artifactId>jna-platform</artifactId>",
    "<artifactId>jackson-databind</artifactId>",
    "copy-rename-maven-plugin",
):
    if forbidden in pom_text:
        raise SystemExit(f"Unwanted upstream build dependency remains in pom.xml: {forbidden}")




# Apply a Push 1 RGB palette to the Device action row (ROW2 / CC102-109).
# Keep the upstream Device mode as the sole implementation; this is a narrow
# source adaptation performed reproducibly during assembly.
device_params_mode = root / "src/main/java/de/mossgrabers/controller/ableton/push/mode/device/DeviceParamsMode.java"
replace_once(device_params_mode,
    """            final int white = this.isPush2 ? PushColorManager.PUSH2_COLOR2_WHITE : PushColorManager.PUSH1_COLOR2_WHITE;
            if (!cd.doesExist ())
                return index == 7 ? white : super.getButtonColor (buttonID);

            final int green = this.isPush2 ? PushColorManager.PUSH2_COLOR2_GREEN : PushColorManager.PUSH1_COLOR2_GREEN;
            final int grey = this.isPush2 ? PushColorManager.PUSH2_COLOR2_GREY_LO : PushColorManager.PUSH1_COLOR2_GREY_LO;
            final int orange = this.isPush2 ? PushColorManager.PUSH2_COLOR2_ORANGE : PushColorManager.PUSH1_COLOR2_ORANGE;
            final int off = this.isPush2 ? PushColorManager.PUSH2_COLOR_BLACK : PushColorManager.PUSH1_COLOR_BLACK;
            final int turquoise = this.isPush2 ? PushColorManager.PUSH2_COLOR2_TURQUOISE_HI : PushColorManager.PUSH1_COLOR2_TURQUOISE_HI;

            switch (index)
            {
                case 0:
                    return cd.isEnabled () ? green : grey;
                case 1:
                    return cd.isParameterPageSectionVisible () ? orange : white;
                case 2:
                    return cd.isExpanded () ? orange : white;
                case 3:
                    return this.surface.getModeManager ().isActive (Modes.DEVICE_CHAINS) ? orange : white;
                case 4:
                    return this.showDevices ? white : orange;
                case 5:
                    if (!this.model.getHost ().supports (Capability.HAS_PINNING))
                        return off;
                    return cd.isPinned () ? turquoise : grey;
                case 6:
                    return cd.isWindowOpen () ? turquoise : grey;
                default:
                case 7:
                    return white;
            }""",
    """            final int off = PushColorManager.PUSH1_COLOR2_BLACK;
            final int white = PushColorManager.PUSH1_COLOR2_WHITE;
            if (!cd.doesExist ())
                return index == 7 ? white : off;

            final int greenOn = PushColorManager.PUSH1_COLOR2_GREEN_HI;
            final int greenOff = PushColorManager.PUSH1_COLOR2_GREEN_LO;
            final int blueOn = PushColorManager.PUSH1_COLOR2_BLUE_HI;
            final int blueOff = PushColorManager.PUSH1_COLOR2_BLUE_LO;
            final int magentaOn = PushColorManager.PUSH1_COLOR2_MAGENTA_HI;
            final int magentaOff = PushColorManager.PUSH1_COLOR2_MAGENTA_LO;
            final int orangeOn = PushColorManager.PUSH1_COLOR2_AMBER_HI;
            final int orangeOff = PushColorManager.PUSH1_COLOR2_AMBER_LO;
            final int yellowOn = PushColorManager.PUSH1_COLOR2_YELLOW_HI;
            final int yellowOff = PushColorManager.PUSH1_COLOR2_YELLOW_LO;
            final int redOn = PushColorManager.PUSH1_COLOR2_RED_HI;
            final int redOff = PushColorManager.PUSH1_COLOR2_RED_LO;
            final int violetOn = PushColorManager.PUSH1_COLOR2_ORCHID_HI;
            final int violetOff = PushColorManager.PUSH1_COLOR2_ORCHID_LO;

            switch (index)
            {
                case 0:
                    return cd.isEnabled () ? greenOn : greenOff;
                case 1:
                    return cd.isParameterPageSectionVisible () ? blueOn : blueOff;
                case 2:
                    return cd.isExpanded () ? magentaOn : magentaOff;
                case 3:
                    return this.surface.getModeManager ().isActive (Modes.DEVICE_CHAINS) ? orangeOn : orangeOff;
                case 4:
                    return this.showDevices ? yellowOff : yellowOn;
                case 5:
                    if (!this.model.getHost ().supports (Capability.HAS_PINNING))
                        return off;
                    return cd.isPinned () ? redOn : redOff;
                case 6:
                    return cd.isWindowOpen () ? violetOn : violetOff;
                default:
                case 7:
                    return white;
            }""",
    "Push 1 Device ROW2 semantic RGB palette")

# Keep DeviceChainsMode upstream-owned while correcting the Push 1 selector row.
# The first hardware row selects slot chains; its LEDs must reflect the actual
# chain count. The inherited second row remains the Device action menu.
device_chains_mode = root / "src/main/java/de/mossgrabers/controller/ableton/push/mode/device/DeviceChainsMode.java"
replace_java_method(device_chains_mode,
    "public int getButtonColor (final ButtonID buttonID)",
    """    public int getButtonColor (final ButtonID buttonID)
    {
        final int index = this.isButtonRow (0, buttonID);
        if (index < 0)
            return super.getButtonColor (buttonID);

        final int existsColor = this.isPush2 ? PushColorManager.PUSH2_COLOR_YELLOW_LO : PushColorManager.PUSH1_COLOR_YELLOW_LO;
        final int offColor = this.isPush2 ? PushColorManager.PUSH2_COLOR_BLACK : PushColorManager.PUSH1_COLOR_BLACK;
        final String [] slotChains = this.model.getCursorDevice ().getSlotChains ();
        return index >= 0 && index < slotChains.length ? existsColor : offColor;
    }""",
    "Push 1 Device Chains selector LED mapping")

# Align the Push 1 physical button rows with the corresponding LCD halves.
# Row 1 owns the upper display half; Row 2 owns the lower display half.
# These adaptations are deliberately local to the affected menus.
def replace_menu_fragment(path: str, old: str, new: str, label: str) -> None:
    target = root / path
    source = target.read_text()
    if new in source and old not in source:
        return
    if source.count(old) != 1:
        raise SystemExit(f"{label}: expected exactly one source block")
    target.write_text(source.replace(old, new, 1))


note_view = "src/main/java/de/mossgrabers/controller/ableton/push/mode/NoteViewSelectMode.java"
replace_menu_fragment(note_view,
    """    private static final Views [] VIEWS_TOP =
    {
        Views.SEQUENCER,
        Views.POLY_SEQUENCER,
        Views.RAINDROPS,
        Views.DRUM,
        Views.DRUM4,
        Views.DRUM8,
        null,
        null
    };""",
    """    private static final Views [] VIEWS_TOP =
    {
        Views.SEQUENCER,
        Views.POLY_SEQUENCER,
        Views.DRUM,
        Views.DRUM4,
        Views.DRUM8,
        null,
        null,
        Views.RAINDROPS
    };""",
    "NoteViewSelect upper-row layout")
replace_menu_fragment(note_view,
    """    public void onFirstRow (final int index, final ButtonEvent event)
    {
        if (event == ButtonEvent.UP)
            this.activateView (VIEWS[index]);
    }


    /** {@inheritDoc} */
    @Override
    public void onSecondRow (final int index, final ButtonEvent event)
    {
        if (event == ButtonEvent.UP)
            this.activateView (VIEWS_TOP[index]);
    }""",
    """    public void onFirstRow (final int index, final ButtonEvent event)
    {
        if (event == ButtonEvent.UP)
            this.activateView (VIEWS_TOP[index]);
    }


    /** {@inheritDoc} */
    @Override
    public void onSecondRow (final int index, final ButtonEvent event)
    {
        if (event == ButtonEvent.UP)
            this.activateView (VIEWS[index]);
    }""",
    "NoteViewSelect row actions")
replace_menu_fragment(note_view,
    """        int index = this.isButtonRow (0, buttonID);
        if (index >= 0)
        {
            final ViewManager viewManager = this.surface.getViewManager ();
            if (VIEWS[index] == null)
                return AbstractFeatureGroup.BUTTON_COLOR_OFF;
            return viewManager.isActive (VIEWS[index]) ? AbstractMode.BUTTON_COLOR_HI : AbstractFeatureGroup.BUTTON_COLOR_ON;
        }

        index = this.isButtonRow (1, buttonID);
        if (index >= 0)
        {
            final ViewManager viewManager = this.surface.getViewManager ();
            if (VIEWS_TOP[index] == null)
                return AbstractFeatureGroup.BUTTON_COLOR_OFF;
            return viewManager.isActive (VIEWS_TOP[index]) ? AbstractMode.BUTTON_COLOR_HI : AbstractFeatureGroup.BUTTON_COLOR_ON;
        }""",
    """        int index = this.isButtonRow (0, buttonID);
        if (index >= 0)
        {
            final ViewManager viewManager = this.surface.getViewManager ();
            if (VIEWS_TOP[index] == null)
                return AbstractFeatureGroup.BUTTON_COLOR_OFF;
            return viewManager.isActive (VIEWS_TOP[index]) ? de.mossgrabers.controller.ableton.push.controller.PushColorManager.PUSH_YELLOW_MD : de.mossgrabers.controller.ableton.push.controller.PushColorManager.PUSH_GREEN_LO;
        }

        index = this.isButtonRow (1, buttonID);
        if (index >= 0)
        {
            final ViewManager viewManager = this.surface.getViewManager ();
            if (VIEWS[index] == null)
                return AbstractFeatureGroup.BUTTON_COLOR_OFF;
            return viewManager.isActive (VIEWS[index]) ? de.mossgrabers.controller.ableton.push.controller.PushColorManager.PUSH_YELLOW_MD : de.mossgrabers.controller.ableton.push.controller.PushColorManager.PUSH_GREEN_LO;
        }""",
    "NoteViewSelect row LEDs")


session_view = "src/main/java/de/mossgrabers/controller/ableton/push/mode/SessionViewSelectMode.java"
replace_menu_fragment(session_view,
    """            case 6:
                this.surface.getModeManager ().setActive (Modes.MARKERS);
                break;

            case 7:
                this.surface.getModeManager ().restore ();
                configuration.toggleScenesClipMode ();
                break;

""",
    "",
    "SessionView move lower actions to Row 2")
replace_menu_fragment(session_view,
    """    /** {@inheritDoc} */
    @Override
    public void updateDisplay1 (final ITextDisplay display)""",
    """    /** {@inheritDoc} */
    @Override
    public void onSecondRow (final int index, final ButtonEvent event)
    {
        if (event != ButtonEvent.UP)
            return;
        if (index == 6)
            this.surface.getModeManager ().setActive (Modes.MARKERS);
        else if (index == 7)
        {
            this.surface.getModeManager ().restore ();
            this.surface.getConfiguration ().toggleScenesClipMode ();
        }
    }


    /** {@inheritDoc} */
    @Override
    public void updateDisplay1 (final ITextDisplay display)""",
    "SessionView Row 2 actions")
replace_menu_fragment(session_view,
    "display.setCell (3, i, (this.isSelected (viewManager, i) ? Push1Display.SELECT_ARROW : \"\") + VIEW_NAMES[i]);",
    "display.setCell (0, i, (this.isSelected (viewManager, i) ? Push1Display.SELECT_ARROW : \"\") + VIEW_NAMES[i]);",
    "SessionView upper LCD row")
replace_menu_fragment(session_view,
    """display.addOptionElement ("", "", false, i == 0 ? "Session view" : "", VIEW_NAMES[i], isMenuBottomSelected, false);""",
    """display.addOptionElement (i == 0 ? "Session view" : "", VIEW_NAMES[i], isMenuBottomSelected, "", "", false, false);""",
    "SessionView upper graphic row")
replace_menu_fragment(session_view,
    """    public String getButtonColorID (final ButtonID buttonID)
    {
        final int index = this.isButtonRow (0, buttonID);
        if (index >= 0)
        {
            if (index < VIEWS.length)
            {
                if (VIEWS[index] == null)
                    return AbstractFeatureGroup.BUTTON_COLOR_OFF;
                final ViewManager viewManager = this.surface.getViewManager ();
                return this.isSelected (viewManager, index) ? AbstractMode.BUTTON_COLOR_HI : AbstractFeatureGroup.BUTTON_COLOR_ON;
            }

            if (index == 6)
                return AbstractFeatureGroup.BUTTON_COLOR_ON;
            if (index == 7)
            {
                final boolean isOn = this.surface.getModeManager ().isActive (Modes.SESSION);
                return isOn ? AbstractMode.BUTTON_COLOR_HI : AbstractFeatureGroup.BUTTON_COLOR_ON;
            }
            return AbstractFeatureGroup.BUTTON_COLOR_OFF;
        }

        return AbstractFeatureGroup.BUTTON_COLOR_OFF;
    }""",
    """    public String getButtonColorID (final ButtonID buttonID)
    {
        int index = this.isButtonRow (0, buttonID);
        if (index >= 0 && index < VIEWS.length)
        {
            if (VIEWS[index] == null)
                return AbstractFeatureGroup.BUTTON_COLOR_OFF;
            final ViewManager viewManager = this.surface.getViewManager ();
            return this.isSelected (viewManager, index) ? AbstractMode.BUTTON_COLOR_HI : AbstractFeatureGroup.BUTTON_COLOR_ON;
        }

        index = this.isButtonRow (1, buttonID);
        if (index == 6)
            return AbstractFeatureGroup.BUTTON_COLOR_ON;
        if (index == 7)
        {
            final boolean isOn = this.surface.getModeManager ().isActive (Modes.SESSION);
            return isOn ? AbstractMode.BUTTON_COLOR_HI : AbstractFeatureGroup.BUTTON_COLOR_ON;
        }
        return AbstractFeatureGroup.BUTTON_COLOR_OFF;
    }""",
    "SessionView row LED ownership")


scales_mode = "src/main/java/de/mossgrabers/controller/ableton/push/mode/ScalesMode.java"
replace_menu_fragment(scales_mode,
    """    public void onFirstRow (final int index, final ButtonEvent event)
    {
        if (event != ButtonEvent.UP)
            return;
        if (index == 0)
        {
            if (this.isPush2)
                this.scales.nextScale ();
            else
                this.scales.prevScale ();
        }
        else if (index > 0 && index < 7)
            this.scales.setScaleOffsetByIndex (index - 1);
        this.update ();
    }""",
    """    public void onFirstRow (final int index, final ButtonEvent event)
    {
        if (event != ButtonEvent.UP)
            return;
        if (index == 0)
        {
            if (this.isPush2)
                this.scales.nextScale ();
            else
                this.scales.prevScale ();
        }
        else if (index > 0 && index < 7)
            this.scales.setScaleOffsetByIndex (index - 1);
        this.update ();
    }""",
    "Scales Row 1 upper offsets")
replace_menu_fragment(scales_mode,
    """    public void onSecondRow (final int index, final ButtonEvent event)
    {
        if (event != ButtonEvent.UP)
            return;
        if (index == 0)
        {
            if (this.isPush2)
                this.scales.prevScale ();
            else
                this.scales.nextScale ();
        }
        else if (index == 7)
            this.scales.toggleChromatic ();
        else
            this.scales.setScaleOffsetByIndex (index + 5);
        this.update ();
    }""",
    """    public void onSecondRow (final int index, final ButtonEvent event)
    {
        if (event != ButtonEvent.UP)
            return;
        if (index == 0)
        {
            if (this.isPush2)
                this.scales.prevScale ();
            else
                this.scales.nextScale ();
        }
        else if (index == 7)
            this.scales.toggleChromatic ();
        else
            this.scales.setScaleOffsetByIndex (index + 5);
        this.update ();
    }""",
    "Scales Row 2 lower offsets")
replace_menu_fragment(scales_mode,
    """            final int offset = this.scales.getScaleOffsetIndex ();
            return this.colorManager.getColorIndex (offset == index - 1 ? AbstractMode.BUTTON_COLOR_HI : AbstractFeatureGroup.BUTTON_COLOR_ON);
        }

        index = this.isButtonRow (1, buttonID);""",
    """            final int offset = this.scales.getScaleOffsetIndex ();
            return this.colorManager.getColorIndex (offset == index - 1 ? AbstractMode.BUTTON_COLOR_HI : AbstractFeatureGroup.BUTTON_COLOR_ON);
        }

        index = this.isButtonRow (1, buttonID);""",
    "Scales Row 1 LED state")
replace_menu_fragment(scales_mode,
    """            final int offset = this.scales.getScaleOffsetIndex ();
            return this.colorManager.getColorIndex (offset == index - 1 + 6 ? AbstractMode.BUTTON_COLOR2_HI : AbstractMode.BUTTON_COLOR2_ON);""",
    """            final int offset = this.scales.getScaleOffsetIndex ();
            return this.colorManager.getColorIndex (offset == index + 5 ? AbstractMode.BUTTON_COLOR2_HI : AbstractMode.BUTTON_COLOR2_ON);""",
    "Scales Row 2 LED state")


fixed_mode = "src/main/java/de/mossgrabers/controller/ableton/push/mode/FixedMode.java"
replace_menu_fragment(fixed_mode,
    """    public void onFirstRow (final int index, final ButtonEvent event)
    {
        if (event != ButtonEvent.UP)
            return;
        this.surface.getConfiguration ().setNewClipLength (index);
        this.surface.getModeManager ().restore ();
    }


    /** {@inheritDoc} */
    @Override
    public void onSecondRow (final int index, final ButtonEvent event)
    {
        if (event != ButtonEvent.UP)
            return;
        this.newCommands[index].execute ();
        this.surface.getModeManager ().restore ();
    }""",
    """    public void onFirstRow (final int index, final ButtonEvent event)
    {
        if (event != ButtonEvent.UP)
            return;
        this.newCommands[index].execute ();
        this.surface.getModeManager ().restore ();
    }


    /** {@inheritDoc} */
    @Override
    public void onSecondRow (final int index, final ButtonEvent event)
    {
        if (event != ButtonEvent.UP)
            return;
        this.surface.getConfiguration ().setNewClipLength (index);
        this.surface.getModeManager ().restore ();
    }""",
    "FixedMode row actions")
replace_menu_fragment(fixed_mode,
    """        final int index = this.isButtonRow (0, buttonID);
        if (index >= 0)
        {
            final Configuration configuration = this.surface.getConfiguration ();
            return this.colorManager.getColorIndex (configuration.getNewClipLength () == index ? AbstractMode.BUTTON_COLOR_HI : AbstractFeatureGroup.BUTTON_COLOR_ON);
        }""",
    """        final int index = this.isButtonRow (1, buttonID);
        if (index >= 0)
        {
            final Configuration configuration = this.surface.getConfiguration ();
            return this.colorManager.getColorIndex (configuration.getNewClipLength () == index ? AbstractMode.BUTTON_COLOR_HI : AbstractFeatureGroup.BUTTON_COLOR_ON);
        }""",
    "FixedMode lower-row length LED feedback")


quantize_mode = "src/main/java/de/mossgrabers/controller/ableton/push/mode/QuantizeMode.java"
replace_java_method(root / quantize_mode, "    public void onKnobValue",
    """    public void onKnobValue (final int index, final int value)
    {
        if (index == 7 && this.model.getHost ().supports (Capability.QUANTIZE_AMOUNT))
            this.surface.getConfiguration ().changeQuantizeAmount (value);
    }""", "Quantize amount capability guard")

replace_menu_fragment(quantize_mode,
    """    public void onFirstRow (final int index, final ButtonEvent event)
    {
        if (event != ButtonEvent.UP)
            return;

        final ITrack cursorTrack = this.model.getCursorTrack ();
        if (!cursorTrack.doesExist ())
            return;

        switch (index)
        {
            case 0, 1, 2, 3, 4:
                cursorTrack.setRecordQuantizationGrid (RecordQuantization.values ()[index]);
                break;

            case 6:
                cursorTrack.toggleRecordQuantizationNoteLength ();
                break;

            default:
                // Not used
                break;
        }
    }


    /** {@inheritDoc} */
    @Override
    public void onSecondRow (final int index, final ButtonEvent event)
    {
        if (event != ButtonEvent.UP)
            return;

        if (index == 1)
            this.surface.getModeManager ().setTemporary (Modes.GROOVE);
    }""",
    """    public void onFirstRow (final int index, final ButtonEvent event)
    {
        if (event == ButtonEvent.UP && index == 1)
            this.surface.getModeManager ().setTemporary (Modes.GROOVE);
    }


    /** {@inheritDoc} */
    @Override
    public void onSecondRow (final int index, final ButtonEvent event)
    {
        if (event != ButtonEvent.UP)
            return;

        final ITrack cursorTrack = this.model.getCursorTrack ();
        if (!cursorTrack.doesExist ())
            return;

        switch (index)
        {
            case 0, 1, 2, 3, 4:
                cursorTrack.setRecordQuantizationGrid (RecordQuantization.values ()[index]);
                break;

            case 6:
                if (this.model.getHost ().supports (Capability.QUANTIZE_INPUT_NOTE_LENGTH))
                    cursorTrack.toggleRecordQuantizationNoteLength ();
                break;

            default:
                // Not used
                break;
        }
    }""",
    "Quantize row actions")
replace_menu_fragment(quantize_mode,
    """        int index = this.isButtonRow (0, buttonID);
        if (index >= 0)
        {
            final RecordQuantization [] values = RecordQuantization.values ();
            final ITrack cursorTrack = this.model.getCursorTrack ();
            final RecordQuantization recQuant = cursorTrack.doesExist () ? cursorTrack.getRecordQuantizationGrid () : RecordQuantization.RES_OFF;
            if (index < values.length)
                return values[index] == recQuant ? AbstractMode.BUTTON_COLOR_HI : AbstractFeatureGroup.BUTTON_COLOR_ON;
            if (index == 6)
                return cursorTrack.isRecordQuantizationNoteLength () ? AbstractMode.BUTTON_COLOR_HI : AbstractFeatureGroup.BUTTON_COLOR_ON;
            return AbstractFeatureGroup.BUTTON_COLOR_OFF;
        }

        index = this.isButtonRow (1, buttonID);""",
    """        int index = this.isButtonRow (1, buttonID);
        if (index >= 0)
        {
            final RecordQuantization [] values = RecordQuantization.values ();
            final ITrack cursorTrack = this.model.getCursorTrack ();
            final RecordQuantization recQuant = cursorTrack.doesExist () ? cursorTrack.getRecordQuantizationGrid () : RecordQuantization.RES_OFF;
            if (index < values.length)
                return values[index] == recQuant ? AbstractMode.BUTTON_COLOR_HI : AbstractFeatureGroup.BUTTON_COLOR_ON;
            if (index == 6)
            {
                if (!this.model.getHost ().supports (Capability.QUANTIZE_INPUT_NOTE_LENGTH))
                    return AbstractFeatureGroup.BUTTON_COLOR_OFF;
                return cursorTrack.isRecordQuantizationNoteLength () ? AbstractMode.BUTTON_COLOR_HI : AbstractFeatureGroup.BUTTON_COLOR_ON;
            }
            return AbstractFeatureGroup.BUTTON_COLOR_OFF;
        }

        index = this.isButtonRow (0, buttonID);""",
    "Quantize row LED feedback")



# PUSHdriver custom palette: 64 distinct, vivid Push 1 hardware colors.
# Every selected entry is an exact DEFAULT_PALETTE RGB triplet. The 64 menu
# slots are split into 32 high-saturation colors and 32 vivid, less forceful
# colors. No synthetic RGB, grayscale, pastel or low-output LED value is used.
import re

push_color_manager = root / "src/main/java/de/mossgrabers/controller/ableton/push/controller/PushColorManager.java"
push_color_source = push_color_manager.read_text()
palette_match = re.search(r"DEFAULT_PALETTE\s*=\s*\{([\s\S]*?)\n\s*\};", push_color_source)
if palette_match is None:
    raise SystemExit("Push 1 color palette: DEFAULT_PALETTE was not found")
push_rgb = re.findall(r"\{\s*0x([0-9A-Fa-f]+),\s*0x([0-9A-Fa-f]+),\s*0x([0-9A-Fa-f]+)\s*\}", palette_match.group(1))
if len(push_rgb) < 128:
    raise SystemExit(f"Push 1 color palette: expected at least 128 RGB entries, found {len(push_rgb)}")

# Push 1 stores fixed RGB output levels, not arbitrary 24-bit colors. Select
# only hardware entries with at least 160/255 output on one LED channel and
# at least 45% chroma; the checker independently enforces both constraints.
push1_hardware_indices = [72, 120, 60, 84, 9, 96, 126, 124, 13, 74, 85, 98, 75, 17, 122, 87, 25, 29, 77, 33, 78, 41, 79, 67, 69, 80, 49, 81, 53, 95, 57, 106, 4, 107, 108, 8, 109, 12, 113, 73, 110, 111, 86, 16, 88, 20, 24, 89, 28, 114, 32, 90, 36, 40, 91, 92, 44, 93, 116, 48, 94, 52, 82, 56]
if len(set(push1_hardware_indices)) != 64:
    raise SystemExit("Push 1 color palette: hardware indices must be unique")

push1_color_names = [
    ("DAW_COLOR_DARK_GRAY", "Deep Red"),
    ("DAW_COLOR_GRAY", "Scarlet"),
    ("DAW_COLOR_GRAY_HALF", "Flame Orange"),
    ("DAW_COLOR_LIGHT_GRAY", "Electric Orange"),
    ("DAW_COLOR_SILVER", "Tangerine"),
    ("DAW_COLOR_DARK_BROWN", "Burnt Amber"),
    ("DAW_COLOR_BROWN", "Golden Olive"),
    ("DAW_COLOR_DARK_BLUE", "Electric Yellow"),
    ("DAW_COLOR_PURPLE_BLUE", "Acid Yellow"),
    ("DAW_COLOR_PURPLE", "Neon Chartreuse"),
    ("DAW_COLOR_PINK", "Electric Lime"),
    ("DAW_COLOR_RED", "Laser Lime"),
    ("DAW_COLOR_ORANGE", "Lime"),
    ("DAW_COLOR_LIGHT_ORANGE", "Vivid Green"),
    ("DAW_COLOR_MOSS_GREEN", "Electric Green"),
    ("DAW_COLOR_GREEN", "Neon Green"),
    ("DAW_COLOR_COLD_GREEN", "Spring Green"),
    ("DAW_COLOR_BLUE", "Bright Mint"),
    ("DAW_COLOR_LIGHT_PURPLE", "Emerald"),
    ("DAW_COLOR_LIGHT_PINK", "Azure"),
    ("DAW_COLOR_ROSE", "Electric Blue"),
    ("DAW_COLOR_REDDISH_BROWN", "Cobalt Blue"),
    ("DAW_COLOR_LIGHT_BROWN", "Pure Blue"),
    ("DAW_COLOR_LIGHT_GREEN", "Indigo"),
    ("DAW_COLOR_BLUISH_GREEN", "Electric Indigo"),
    ("DAW_COLOR_GREEN_BLUE", "Ultramarine"),
    ("DAW_COLOR_LIGHT_BLUE", "Violet"),
    ("PUSH1_COLOR_28_MINT_GREEN", "Electric Magenta"),
    ("PUSH1_COLOR_29_SPRING_GREEN", "Hot Pink"),
    ("PUSH1_COLOR_30_DARK_TEAL", "Fuchsia"),
    ("PUSH1_COLOR_31_DEEP_TEAL", "Crimson"),
    ("PUSH1_COLOR_32_AQUA_MINT", "Coral"),
    ("PUSH1_COLOR_33_AQUA", "Vermilion"),
    ("PUSH1_COLOR_34_DEEP_AQUA", "Copper Orange"),
    ("PUSH1_COLOR_35_NIGHT_TEAL", "Apricot Orange"),
    ("PUSH1_COLOR_36_SKY_BLUE", "Golden Yellow"),
    ("PUSH1_COLOR_37_AZURE", "Lemon"),
    ("PUSH1_COLOR_38_DEEP_TEAL_BLUE", "Lime Yellow"),
    ("PUSH1_COLOR_39_MIDNIGHT_BLUE", "Chartreuse"),
    ("PUSH1_COLOR_40_CORNFLOWER", "Citrus Green"),
    ("PUSH1_COLOR_41_BLUE", "Leaf Green"),
    ("PUSH1_COLOR_42_NAVY", "Neon Lime"),
    ("PUSH1_COLOR_43_MIDNIGHT_NAVY", "Bright Chartreuse"),
    ("PUSH1_COLOR_44_PERIWINKLE", "Electric Green Light"),
    ("PUSH1_COLOR_45_ROYAL_BLUE", "Bright Green"),
    ("PUSH1_COLOR_46_DEEP_BLUE", "Spring Green Light"),
    ("PUSH1_COLOR_47_DARK_NAVY", "Fresh Green"),
    ("PUSH1_COLOR_48_VIOLET", "Mint Green"),
    ("PUSH1_COLOR_49_PURPLE", "Aqua Mint"),
    ("PUSH1_COLOR_50_DEEP_PURPLE", "Sea Green"),
    ("PUSH1_COLOR_51_DARK_PURPLE", "Turquoise"),
    ("PUSH1_COLOR_52_MAGENTA", "Sky Blue"),
    ("PUSH1_COLOR_53_FUCHSIA", "Cornflower Blue"),
    ("PUSH1_COLOR_54_DEEP_MAGENTA", "Azure Blue"),
    ("PUSH1_COLOR_55_DARK_MAGENTA", "Royal Blue"),
    ("PUSH1_COLOR_56_HOT_PINK", "Periwinkle Blue"),
    ("PUSH1_COLOR_57_PINK", "Periwinkle"),
    ("PUSH1_COLOR_58_DEEP_PINK", "Lavender Violet"),
    ("PUSH1_COLOR_59_WINE", "Purple"),
    ("PUSH1_COLOR_60_VERMILION", "Orchid"),
    ("PUSH1_COLOR_61_BURNT_ORANGE", "Magenta Pink"),
    ("PUSH1_COLOR_62_OCHRE", "Berry"),
    ("PUSH1_COLOR_63_OLIVE_GREEN", "Rose Pink"),
    ("PUSH1_COLOR_64_ROSE_EXTRA", "Rose Red"),
]

daw_color = root / "src/main/java/de/mossgrabers/framework/daw/DAWColor.java"
daw_source = daw_color.read_text()
enum_start = daw_source.index("{", daw_source.index("public enum DAWColor")) + 1
enum_end = daw_source.index("\n\n\n    private static final List", enum_start)
enum_entries = ['    /** Internal fallback color; not displayed in the 64-color menu. */\n    COLOR_OFF("Off", new ColorEx (0.5, 0.5, 0.5)),']
for index, (constant, display_name) in enumerate(push1_color_names):
    hardware_index = push1_hardware_indices[index]
    red, green, blue = (int(component, 16) for component in push_rgb[hardware_index])
    suffix = ";" if index == len(push1_color_names) - 1 else ","
    enum_entries.append(
        f'    /** Push 1 palette color {index}: {display_name}. */\n'
        f'    {constant}("{display_name}", new ColorEx ({red / 255.0:.12g}, {green / 255.0:.12g}, {blue / 255.0:.12g})){suffix}'
    )
daw_source = daw_source[:enum_start] + "\n" + "\n".join(enum_entries) + daw_source[enum_end:]
daw_color.write_text(daw_source)

# Register every menu color to its exact static Push 1 LED palette index.
registration_start = push_color_source.index("        this.registerColorIndex (DAWColor.COLOR_OFF,")
registration_end_marker = "        this.registerColorIndex (DAWColor.DAW_COLOR_LIGHT_BLUE, isPush2 ? 96 : 41);"
registration_end = push_color_source.index(registration_end_marker, registration_start) + len(registration_end_marker)
registration = (
    "        final int [] push1PaletteIndices = new int [] { 0, 72, 120, 60, 84, 9, 96, 126, 124, 13, 74, 85, 98, 75, 17, 122, 87, 25, 29, 77, 33, 78, 41, 79, 67, 69, 80, 49, 81, 53, 95, 57, 106, 4, 107, 108, 8, 109, 12, 113, 73, 110, 111, 86, 16, 88, 20, 24, 89, 28, 114, 32, 90, 36, 40, 91, 92, 44, 93, 116, 48, 94, 52, 82, 56 };\n"
    "        for (int i = 0; i < DAWColor.values ().length; i++)\n"
    "            this.registerColorIndex (DAWColor.values ()[i], push1PaletteIndices[i]);"
)
push_color_source = push_color_source[:registration_start] + registration + push_color_source[registration_end:]
push_color_manager.write_text(push_color_source)

# Keep COLOR_OFF as the internal no-color fallback, but expose only the 64
# chromatic hardware choices in the existing one-page Color view.
color_view = root / "src/main/java/de/mossgrabers/framework/view/ColorView.java"
replace_once(color_view,
    "        this.pages = 1 + (dawColors.length - 1) / this.pageSize;",
    "        this.pages = 1 + (dawColors.length - 2) / this.pageSize;",
    "ColorView excludes internal COLOR_OFF fallback from page count")
replace_once(color_view,
    "            padGrid.light (36 + i, index < dawColors.length ? dawColors[index].name () : IPadGrid.GRID_OFF);",
    "            padGrid.light (36 + i, index + 1 < dawColors.length ? dawColors[index + 1].name () : IPadGrid.GRID_OFF);",
    "ColorView excludes internal COLOR_OFF fallback from grid")
replace_once(color_view,
    "        if (color < dawColors.length)\n        {\n            final ColorEx entry = dawColors[color].getColor ();",
    "        if (color + 1 < dawColors.length)\n        {\n            final ColorEx entry = dawColors[color + 1].getColor ();",
    "ColorView excludes internal COLOR_OFF fallback from selection")


# Defer all Push 1 label shortening until the physical cell/block width is known.
# Keep the upstream ASCII transliteration and selected-item markers unchanged.
track_mode = root / "src/main/java/de/mossgrabers/controller/ableton/push/mode/track/AbstractTrackMode.java"
replace_once(track_mode,
    "            final String n = StringUtils.shortenAndFixASCII (trackName, isSel ? 7 : 8);\n"
    "            d.setCell (3, i, isSel ? Push1Display.SELECT_ARROW + n : n);",
    "            final String n = de.mossgrabers.controller.ableton.push.controller.Push1DisplayText.fitAscii ((isSel ? Push1Display.SELECT_ARROW : \"\") + trackName, 8);\n"
    "            d.setCell (3, i, n);",
    "Push 1 track names truncate after selection marker")

device_layer_mode = root / "src/main/java/de/mossgrabers/controller/ableton/push/mode/device/DeviceLayerMode.java"
replace_once(device_layer_mode,
    "            final String sendName = StringUtils.optimizeName (layerBank.getEditSendName (i), 12);",
    "            final String sendName = de.mossgrabers.controller.ableton.push.controller.Push1DisplayText.fit (layerBank.getEditSendName (i), 12);",
    "Push 1 layer send names use display fitter")
replace_once(device_layer_mode,
    "            final String n = StringUtils.shortenAndFixASCII (layer.getName (), layer.isSelected () ? 7 : 8);\n"
    "            display.setCell (3, i, layer.isSelected () ? Push1Display.SELECT_ARROW + n : n);",
    "            final String n = de.mossgrabers.controller.ableton.push.controller.Push1DisplayText.fitAscii ((layer.isSelected () ? Push1Display.SELECT_ARROW : \"\") + layer.getName (), 8);\n"
    "            display.setCell (3, i, n);",
    "Push 1 layer names truncate after selection marker")

session_mode = root / "src/main/java/de/mossgrabers/controller/ableton/push/mode/SessionMode.java"
replace_once(session_mode,
    "                final String n = StringUtils.shortenAndFixASCII (scene.getName (8), isSel ? 7 : 8);\n"
    "                display.setCell (row, col, isSel ? Push1Display.SELECT_ARROW + n : n);",
    "                final String n = de.mossgrabers.controller.ableton.push.controller.Push1DisplayText.fitAscii ((isSel ? Push1Display.SELECT_ARROW : \"\") + scene.getName (), 8);\n"
    "                display.setCell (row, col, n);",
    "Push 1 scene names truncate after selection marker")
replace_once(session_mode,
    "                String name = slot.getName (8);",
    "                String name = slot.getName ();",
    "Push 1 clip names retain full source text")
replace_once(session_mode,
    "                display.setCell (row, col, StringUtils.shortenAndFixASCII (name, 8));",
    "                display.setCell (row, col, de.mossgrabers.controller.ableton.push.controller.Push1DisplayText.fitAscii (name, 8));",
    "Push 1 clip names use display fitter")

marker_mode = root / "src/main/java/de/mossgrabers/controller/ableton/push/mode/MarkerMode.java"
replace_once(marker_mode,
    "                display.setCell (3, i, StringUtils.shortenAndFixASCII (getMarkerName (marker), 8));",
    "                display.setCell (3, i, de.mossgrabers.controller.ableton.push.controller.Push1DisplayText.fitAscii (getMarkerName (marker), 8));",
    "Push 1 marker names use display fitter")
replace_once(marker_mode,
    "            final String menuBottomName = StringUtils.shortenAndFixASCII (getMarkerName (marker), 12);",
    "            final String menuBottomName = de.mossgrabers.controller.ableton.push.controller.Push1DisplayText.fitAscii (getMarkerName (marker), 12);",
    "Push 1 marker menu names use display fitter")

browser_mode = root / "src/main/java/de/mossgrabers/controller/ableton/push/mode/device/DeviceBrowserMode.java"

# Ableton Push 1 Browser IN/OUT shifts the visible filter-column window.
# Reuse IBrowser's selected-filter-column cursor as the viewport anchor so
# DeviceBrowserMode keeps its upstream method inventory and Shift+arrows retain
# their separate content-type paging behavior.
replace_java_method(browser_mode,
    "    private Optional<IBrowserColumn> getFilterColumn (final int index)",
    """    private Optional<IBrowserColumn> getFilterColumn (final int index)
    {
        if (index < 0)
            return Optional.empty ();

        final IBrowser browser = this.model.getBrowser ();
        final boolean [] browserDisplayFilter = this.surface.getConfiguration ().getBrowserDisplayFilter ();
        final IBrowserColumn selectedColumn = browser.getSelectedFilterColumn ();
        final int selectedIndex = selectedColumn == null ? 0 : selectedColumn.getIndex ();
        int offset = 0;
        for (int i = 0; i < selectedIndex && i < browser.getFilterColumnCount () && i < browserDisplayFilter.length; i++)
        {
            if (browserDisplayFilter[i])
                offset++;
        }

        final int target = offset + index;
        int visibleColumn = -1;
        for (int i = 0; i < browser.getFilterColumnCount () && i < browserDisplayFilter.length; i++)
        {
            if (!browserDisplayFilter[i])
                continue;
            visibleColumn++;
            if (visibleColumn == target)
                return Optional.of (browser.getFilterColumn (i));
        }
        return Optional.empty ();
    }""",
    "Push 1 Browser horizontal filter-column viewport")

replace_once(browser_mode,
    "                this.filterColumn = fc.get ().getIndex ();",
    "                this.filterColumn = index;",
    "Push 1 Browser encoder tracks visible column slot")

source = browser_mode.read_text ()
old_filter_slot = "                this.filterColumn = fi;"
if source.count (old_filter_slot) != 2:
    raise SystemExit ("Push 1 Browser item navigation: expected two visible-slot assignments")
browser_mode.write_text (source.replace (old_filter_slot, "                this.filterColumn = index;"))

replace_once(browser_mode,
    "                browser.selectNextFilterItem (this.filterColumn);",
    "                browser.selectNextFilterItem (fi);",
    "Push 1 Browser next-item uses underlying API column index")
replace_once(browser_mode,
    "                browser.selectPreviousFilterItem (this.filterColumn);",
    "                browser.selectPreviousFilterItem (fi);",
    "Push 1 Browser previous-item uses underlying API column index")

replace_once(browser_mode,
    "                selectedResult = selectedResult == null || selectedResult.isBlank () ? \"None\" : StringUtils.shortenAndFixASCII (selectedResult, 18);",
    "                selectedResult = selectedResult == null || selectedResult.isBlank () ? \"None\" : de.mossgrabers.controller.ableton.push.controller.Push1DisplayText.fitAscii (selectedResult, 18);",
    "Push 1 browser selected result uses display fitter")
replace_once(browser_mode,
    "                    String name = column.isEmpty () ? \"\" : StringUtils.shortenAndFixASCII (column.get ().getName (), 8);\n"
    "                    if (i == this.filterColumn)\n"
    "                        name = Push1Display.SELECT_ARROW + name;\n"
    "                    display.setCell (0, i, name).setCell (1, i, getColumnName (column));",
    "                    String name = column.isEmpty () ? \"\" : column.get ().getName ();\n"
    "                    if (i == this.filterColumn)\n"
    "                        name = Push1Display.SELECT_ARROW + name;\n"
    "                    display.setCell (0, i, de.mossgrabers.controller.ableton.push.controller.Push1DisplayText.fitAscii (name, 8)).setCell (1, i, getColumnName (column));",
    "Push 1 browser filter names use display fitter")
replace_once(browser_mode,
    "                        display.setBlock (i % 4, i / 4, (results[i].isSelected () ? Push1Display.SELECT_ARROW : \" \") + StringUtils.shortenAndFixASCII (results[i].getName (), 16));",
    "                        display.setBlock (i % 4, i / 4, de.mossgrabers.controller.ableton.push.controller.Push1DisplayText.fitAscii ((results[i].isSelected () ? Push1Display.SELECT_ARROW : \" \") + results[i].getName (), 17));",
    "Push 1 browser preset names use complete block width")
replace_once(browser_mode,
    "                    final String itemName = items[i].getName ();\n"
    "                    String text = (items[i].isSelected () ? Push1Display.SELECT_ARROW : \" \") + StringUtils.shortenAndFixASCII (itemName, 18) + \"                \";\n"
    "                    if (itemName != null && !itemName.isEmpty ())\n"
    "                    {\n"
    "                        final String hitStr = \"(\" + items[i].getHitCount () + \")\";\n"
    "                        text = text.substring (0, 17 - hitStr.length ()) + hitStr;\n"
    "                    }\n"
    "                    display.setBlock (i % 4, i / 4, text);",
    "                    final String itemName = items[i].getName ();\n"
    "                    final String hitStr = itemName == null || itemName.isEmpty () ? \"\" : \"(\" + items[i].getHitCount () + \")\";\n"
    "                    final String text = (items[i].isSelected () ? Push1Display.SELECT_ARROW : \" \")\n"
    "                        + de.mossgrabers.controller.ableton.push.controller.Push1DisplayText.fitAscii (itemName, 16 - hitStr.length ()) + hitStr;\n"
    "                    display.setBlock (i % 4, i / 4, text);",
    "Push 1 browser filter names preserve hit counts after ellipsis fitting")

note_view_select = root / "src/main/java/de/mossgrabers/controller/ableton/push/mode/NoteViewSelectMode.java"
replace_once(note_view_select,
    "                    value = (viewManager.isActive (VIEWS[i]) ? Push1Display.SELECT_ARROW : \"\") + StringUtils.optimizeName (view.getName (), 8);",
    "                    value = de.mossgrabers.controller.ableton.push.controller.Push1DisplayText.fit ((viewManager.isActive (VIEWS[i]) ? Push1Display.SELECT_ARROW : \"\") + view.getName (), 8);",
    "Push 1 note view names use complete cell width")
replace_once(note_view_select,
    "                    value = (viewManager.isActive (VIEWS_TOP[i]) ? Push1Display.SELECT_ARROW : \"\") + StringUtils.optimizeName (view.getName (), 8);",
    "                    value = de.mossgrabers.controller.ableton.push.controller.Push1DisplayText.fit ((viewManager.isActive (VIEWS_TOP[i]) ? Push1Display.SELECT_ARROW : \"\") + view.getName (), 8);",
    "Push 1 top note view names use complete cell width")

note_repeat = root / "src/main/java/de/mossgrabers/controller/ableton/push/mode/NoteRepeatMode.java"
old_mode_name = "StringUtils.optimizeName (mode.getName (), 8)"
new_mode_name = "de.mossgrabers.controller.ableton.push.controller.Push1DisplayText.fit (mode.getName (), 8)"
source = note_repeat.read_text ()
if new_mode_name not in source or old_mode_name in source:
    if source.count (old_mode_name) != 2:
        raise SystemExit ("Push 1 arpeggiator mode names: expected exactly two early-truncation call sites")
    note_repeat.write_text (source.replace (old_mode_name, new_mode_name))

note_mode = root / "src/main/java/de/mossgrabers/controller/ableton/push/mode/NoteMode.java"
replace_once(note_mode,
    "StringUtils.optimizeName (occurrence.getName (), 8)",
    "de.mossgrabers.controller.ableton.push.controller.Push1DisplayText.fit (occurrence.getName (), 8)",
    "Push 1 occurrence names use display fitter")
replace_once(note_mode,
    "StringUtils.optimizeName (occurrence.getName (), 9)",
    "de.mossgrabers.controller.ableton.push.controller.Push1DisplayText.fit (occurrence.getName (), 9)",
    "Push 1 occurrence menu names use display fitter")

# The layout helper owns all physical row widths; do not duplicate 68 here.
# Keep per-track Drum/Drum64 patching in a focused, independently reviewable module.
apply_drum_track_state (root, replace_once)

push_display = root / "src/main/java/de/mossgrabers/controller/ableton/push/controller/Push1Display.java"
replace_once(push_display,
    "Push1DisplayProtocol.encodeLine (row, Push1DisplayText.fit (text, 68))",
    "Push1DisplayProtocol.encodeLine (row, Push1DisplayLayout.fitRow (text))",
    "Push 1 row fitting uses shared geometry")


# PUSHdriver Chords 2: preserve the upstream chord-tone sets while moving the
# mapped root one octave above the voicing. Append the enum constant to avoid
# changing the ordinals of existing upstream Views identifiers.
views = root / "src/main/java/de/mossgrabers/framework/view/Views.java";
replace_once(views,
    "    DUMMY6;",
    "    DUMMY6,\n    /** View for playing inverted chords. */\n    CHORDS_2;",
    "Chords 2 view ID");
replace_once(views,
    '    public static final String              NAME_CHORDS         = "Chords";',
    '    public static final String              NAME_CHORDS         = "Chords";\n    /** The name of the inverted chord view. */\n    public static final String              NAME_CHORDS_2       = "Chords 2";',
    "Chords 2 view name");
replace_once(views,
    "        NOTE_VIEWS.add (CHORDS);",
    "        NOTE_VIEWS.add (CHORDS);\n        NOTE_VIEWS.add (CHORDS_2);",
    "Chords 2 note-view inventory");
replace_once(views,
    "        VIEW_NAMES.put (NAME_CHORDS, CHORDS);",
    "        VIEW_NAMES.put (NAME_CHORDS, CHORDS);\n        VIEW_NAMES.put (NAME_CHORDS_2, CHORDS_2);",
    "Chords 2 view-name lookup");

setup = root / "src/main/java/de/mossgrabers/controller/ableton/push/PushControllerSetup.java";
replace_once(setup,
    "import de.mossgrabers.controller.ableton.push.view.ChordsView;",
    "import de.mossgrabers.controller.ableton.push.view.ChordsView;\nimport de.mossgrabers.controller.ableton.push.view.Chords2View;",
    "Chords 2 view import");
replace_once(setup,
    "        viewManager.register (Views.CHORDS, new ChordsView (surface, this.model));",
    "        viewManager.register (Views.CHORDS, new ChordsView (surface, this.model));\n        viewManager.register (Views.CHORDS_2, new Chords2View (surface, this.model));",
    "Chords 2 view registration");

note_select = root / "src/main/java/de/mossgrabers/controller/ableton/push/mode/NoteViewSelectMode.java";
replace_once(note_select,
    """    private static final Views [] VIEWS_TOP =
    {
        Views.SEQUENCER,
        Views.POLY_SEQUENCER,
        Views.DRUM,
        Views.DRUM4,
        Views.DRUM8,
        null,
        null,
        Views.RAINDROPS
    };""",
    """    private static final Views [] VIEWS_TOP =
    {
        Views.SEQUENCER,
        Views.POLY_SEQUENCER,
        Views.DRUM,
        Views.DRUM4,
        Views.DRUM8,
        Views.RAINDROPS,
        Views.CHORDS_2,
        null
    };""",
    "Chords 2 after the final existing Note view");


# Push 1 pads are configured for polyphonic key pressure at startup. The
# Bitwig MIDI input must subscribe to A0 messages as well as note-on/off;
# otherwise the device's pressure SysEx mode and the production callbacks
# disagree about the message family delivered to the extension.
setup = root / "src/main/java/de/mossgrabers/controller/ableton/push/PushControllerSetup.java"
replace_once(setup,
    'final IMidiInput input = midiAccess.createInput ("Pads", "80????" /* Note off */,\n'
    '                "90????" /* Note on */, "B040??" /* Sustain pedal */);',
    'final IMidiInput input = midiAccess.createInput ("Pads", "80????" /* Note off */,\n'
    '                "90????" /* Note on */, "A0????" /* Polyphonic aftertouch */,\n'
    '                "B040??" /* Sustain pedal */);',
    "Push 1 polyphonic aftertouch MIDI input filter")

# Polyphonic aftertouch belongs to every live note-playing view. Chords and
# Chords 2 were omitted even though their pads play scale-mapped MIDI notes;
# Drum4 and Drum8 were also absent upstream. Raindrops is a clip-editing
# sequencer, so it must not receive the live-note aftertouch command.
replace_once(setup,
    "        final Views [] views =\n"
    "        {\n"
    "            Views.PLAY,\n"
    "            Views.PIANO,\n"
    "            Views.DRUM,\n"
    "            Views.DRUM64\n"
    "        };",
    "        final Views [] views =\n"
    "        {\n"
    "            Views.PLAY,\n"
    "            Views.CHORDS,\n"
    "            Views.PIANO,\n"
    "            Views.DRUM,\n"
    "            Views.DRUM4,\n"
    "            Views.DRUM8,\n"
    "            Views.CHORDS_2,\n"
    "            Views.DRUM64\n"
    "        };",
    "Push 1 aftertouch registration for all live note-playing views")

# Use the Push-specific relative encoder codec instead of the generic decoder.
# This validates the signed 7-bit wire range and rounds positive/negative
# fractional deltas symmetrically before parameter-bound saturation.
replace_once(setup,
    "import de.mossgrabers.framework.controller.valuechanger.TwosComplementValueChanger;",
    "import de.mossgrabers.controller.ableton.push.controller.Push1RelativeValueChanger;",
    "Push 1 strict relative encoder codec import")
replace_once(setup,
    "this.valueChanger = new TwosComplementValueChanger (1024, 10);",
    "this.valueChanger = new Push1RelativeValueChanger (1024, 10);",
    "Push 1 strict relative encoder codec selection")

# Chords 2 raises only the pad root. Generate chord extension tones from
# the original scale-mapped root; using the raised root here would transpose
# every extension by an octave instead of producing a root-on-top voicing.
chord_view = root / "src/main/java/de/mossgrabers/framework/view/AbstractChordView.java"
replace_once(chord_view,
    "        final int [] chord = this.scales.getChord (note, CHORD_INTERVALS[row]);",
    "        final int [] chord = this.getChordNotes (key, note, row, velocity);",
    "Chords 2 keeps extension tones in the original octave")
replace_once(chord_view,
    "    /** {@inheritDoc} */\n    @Override\n    public void onGridNote (final int key, final int velocity)",
    "    /**\n     * Get the root used to generate chord extension tones.\n     *\n     * @param key The physical grid key\n     * @param mappedNote The note mapped for the played root\n     * @return The scale-mapped root for chord extensions\n     */\n    protected int getChordBaseNote (final int key, final int mappedNote)\n    {\n        return mappedNote;\n    }\n\n    /** {@inheritDoc} */\n    @Override\n    public void onGridNote (final int key, final int velocity)",
    "Chords 2 chord-root extension hook")

replace_once(chord_view,
    "    /** {@inheritDoc} */\n    @Override\n    public void onGridNote (final int key, final int velocity)",
    "    /**\n     * Generate the additional notes for a chord pad. Subclasses may enrich the voicing.\n     *\n     * @param key The physical grid key\n     * @param mappedNote The mapped note played by the pad\n     * @param row The chord row\n     * @param velocity The incoming velocity (zero means note-off)\n     * @return The additional chord notes, excluding the played root\n     */\n    protected int [] getChordNotes (final int key, final int mappedNote, final int row, final int velocity)\n    {\n        return this.scales.getChord (this.getChordBaseNote (key, mappedNote), CHORD_INTERVALS[row]);\n    }\n\n    /** {@inheritDoc} */\n    @Override\n    public void onGridNote (final int key, final int velocity)",
    "Chords 2 enriched chord-note hook")



# Channel numbers are zero-based. Validate them before adding them to status
# nibbles: otherwise channel 16 can silently become a different MIDI command
# (for example Note On 0x90 + 16 becomes Polyphonic Aftertouch 0xA0).
midi_output_base = root / "src/main/java/de/mossgrabers/framework/daw/midi/AbstractMidiOutput.java"
replace_java_method(midi_output_base, "    public void sendCCEx (final int channel, final int cc, final int value)",
    """    public void sendCCEx (final int channel, final int cc, final int value)
    {
        Push1MidiMessage.validateChannel (channel);
        this.sendMidiShort (MidiConstants.CMD_CC + channel, cc, value);
    }""", "Push 1 CC channel bounds")
replace_java_method(midi_output_base, "    public void sendNoteEx (final int channel, final int note, final int velocity)",
    """    public void sendNoteEx (final int channel, final int note, final int velocity)
    {
        Push1MidiMessage.validateChannel (channel);
        this.sendMidiShort (MidiConstants.CMD_NOTE_ON + channel, note, velocity);
    }""", "Push 1 note channel bounds")
replace_java_method(midi_output_base, "    public void sendPolyphonicAftertouch (final int channel, final int data1, final int data2)",
    """    public void sendPolyphonicAftertouch (final int channel, final int data1, final int data2)
    {
        Push1MidiMessage.validateChannel (channel);
        this.sendMidiShort (MidiConstants.CMD_POLY_AFTERTOUCH + channel, data1, data2);
    }""", "Push 1 polyphonic aftertouch channel bounds")
replace_java_method(midi_output_base, "    public void sendChannelAftertouch (final int channel, final int data1, final int data2)",
    """    public void sendChannelAftertouch (final int channel, final int data1, final int data2)
    {
        Push1MidiMessage.validateChannel (channel);
        this.sendMidiShort (MidiConstants.CMD_CHANNEL_AFTERTOUCH + channel, data1, data2);
    }""", "Push 1 channel aftertouch channel bounds")
replace_java_method(midi_output_base, "    public void sendPitchbend (final int channel, final int data1, final int data2)",
    """    public void sendPitchbend (final int channel, final int data1, final int data2)
    {
        Push1MidiMessage.validateChannel (channel);
        this.sendMidiShort (MidiConstants.CMD_PITCHBEND + channel, data1, data2);
    }""", "Push 1 pitch-bend channel bounds")
replace_java_method(midi_output_base, "    public void sendProgramChange (final int channel, final int bankMSB, final int bankLSB, final int value)",
    """    public void sendProgramChange (final int channel, final int bankMSB, final int bankLSB, final int value)
    {
        Push1MidiMessage.validateChannel (channel);
        Push1MidiMessage.validateDataByte (bankMSB, "MIDI bank MSB");
        Push1MidiMessage.validateDataByte (bankLSB, "MIDI bank LSB");
        Push1MidiMessage.validateDataByte (value, "MIDI program");
        this.sendCCEx (channel, 0, bankMSB);
        this.sendCCEx (channel, 32, bankLSB);
        this.sendMidiShort (MidiConstants.CMD_PROGRAM_CHANGE + channel, value, 0);
    }""", "Push 1 program-change transaction validation")



