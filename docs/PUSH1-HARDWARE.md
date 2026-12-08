# PUSHdriver — Push 1 hardware and protocol profile

This document records the hardware facts used by the Push 1-only implementation. It deliberately separates published specifications, reverse-engineered protocol details, and facts that are not sufficiently documented to claim as exact.

## Physical controls relevant to the extension

The original Ableton Push has:

- an 8 × 8 matrix of 64 velocity- and pressure-sensitive RGB pads;
- 11 touch-sensitive rotary encoders;
- a four-line alphanumeric LCD;
- a touch strip (about 12 cm) and 24 navigation LEDs;
- dedicated buttons, two footswitch inputs, and USB connectivity.

The controller is USB-powered; the supplied external power adapter can increase display and LED brightness. Push 1 is controlled by the host computer and does not expose the Push 2 pixel-display USB/HID interface.

References:
- [Ableton — Using Push 1](https://www.ableton.com/en/manual/using-push-1/)
- [Ableton — Push minimum requirements](https://help.ableton.com/hc/fr-fr/articles/115000036770-Configuration-minimale-requise-pour-Push)
- [Push 1 hardware overview and published specifications](https://www.guitarcenter.com/Ableton/Push-Software-Controller-Instrument-1355760441050.gc)

## Pad coordinates and MIDI note orientation

The Push 1 MIDI reference identifies the **bottom-left** pad as note 36 and the **top-right** pad as note 99. PUSHdriver's physical pad coordinates use a bottom-left origin: column 0 is the left edge, row 0 is the bottom edge, and row indexes increase toward the top. Thus note 36 is `(column 0, row 0)` and note 99 is `(column 7, row 7)`.

The virtual desktop simulator renders rows in normal screen order (top to bottom), so it deliberately reverses the physical row index when placing buttons in its Swing grid. Its top-left visual pad is note 92; its bottom-left visual pad is note 36. This is a presentation transform only: MIDI note identities and production pad mappings are unchanged.

Reference: [Ableton Push MIDI Programming Reference — Pads](https://chor.ist/push/midi.html).

## Footswitch routing in the current Bitwig profile

The pinned PushControllerSetup creates the Push MIDI input with the filters `80????` (Note Off), `90????` (Note On), and `B040??` (Sustain pedal). Footswitch 1 therefore arrives as raw CC64 sustain input. It is not routed through the configurable FootswitchCommand and must not be duplicated by an extension output.

Footswitch 2 is CC69 and is registered as the configurable FootswitchCommand (configuration index 0). Its tested default action is Sustain Pedal, which emits CC64 value 127 on press and 0 on release. Consequently, both footswitches can produce sustain by default through different paths. The Footswitch 2 action is configurable in Bitwig; this default differs from the Live manual's Record / double-tap New behavior and is not claimed as exact Live parity.

## LCD: exact logical dimensions and known limits

The extension and the reverse-engineered Push 1 display protocol agree on these exact logical dimensions:

- **4 rows × 68 character positions** (272 character positions total);
- each row is divided into **four 17-character blocks**;
- the device accepts seven-bit character data;
- one SysEx message updates one complete row.

The four 17-character blocks are not arbitrary text columns: they correspond
to **four separate physical LCD modules placed side by side**. Each module
contains four rows × 17 character positions. The full display is therefore
a 4-module horizontal assembly, with a global coordinate system of row
0–3 and column 0–67. The virtual display exposes both coordinate systems:
module 0–3 with local column 0–16, and the combined 68-column row.

The inherited Push 1 display API also exposes eight logical cells per row.
Their physical character widths alternate **9, 8, 9, 8, 9, 8, 9, 8**.
Every adjacent pair (9 + 8) exactly fills one 17-character LCD module.
Thus a block/module maps to two logical cells, not to an independently
resizable panel. The extension and virtual device now use the same
`Push1DisplayLayout` constants and coordinate conversion methods, so module
positions, block widths, cell offsets and row dimensions cannot drift apart
silently.

The firmware's Push-specific glyph codes are seven-bit character values and
must be preserved as character codes through the LCD SysEx path. They are
not Unicode code points or ordinary ASCII substitutions on the physical
display. The simulator therefore stores and exposes raw character codes.

The reverse-engineered firmware data also provides the exact eight
programmable custom glyphs as **5 × 8 dot matrices** (five right-aligned bits
in each of eight row bytes): codes 0–7 are up arrow, down arrow, three rows,
slider-left, slider-right, slider-center, slider-empty and folder. These
bitmaps are now represented in `Push1DisplayGlyphs` and exposed by the
virtual device for pixel-level tests. Standard ROM glyphs (for example the
degree and division symbols) remain firmware-owned and are not guessed or
recreated by the project. The 5 × 8 dot matrix is a character-glyph size, not
a measurement of the LCD glass or its physical active area. Exact module
spacing, panel part number and physical dimensions remain unverified.

The original LCD is an **alphanumeric character LCD**, not a pixel-addressable colour display. Reverse-engineered firmware character data indicates 5 × 8 pixel glyph patterns for the character set, but this is not a vendor-published panel resolution. The exact LCD module part number, physical active-area dimensions in millimetres, controller IC revision, and glass technology have not been established from an authoritative Ableton service document. PUSHdriver therefore does not invent those measurements or attempt Push 2-style pixel rendering.

References:
- [Ableton forum — reverse-engineered Push LCD SysEx format](https://forum.ableton.com/viewtopic.php?t=193744)
- [Push 1 firmware character glyph extraction](https://gist.github.com/eeropic/cf679d65d3b7299668e1281ad0efcf5c)
- [Push MIDI reference — text display dimensions and chunking](https://chor.ist/push/midi.html)

## Push 1 MIDI protocol

Push 1 communicates through USB-MIDI. The implementation uses MIDI 1.0 message classes appropriate to each control:

- Note On/Off for note and pad events;
- Control Change for buttons, encoders, and LED feedback;
- pitch-bend/pressure-related messages for the touch strip and expressive controls;
- manufacturer-specific SysEx for the LCD, pad/lower-row RGB overrides and supported hardware configuration.

### Pad input and output contract

- Physical pad notes are 36–99 on MIDI channel 1. Note On carries the firmware-calibrated velocity 1–127; Note Off releases the same note. Startup explicitly selects polyphonic key aftertouch with Push 1 SysEx 0x5C (value 0), so pressure arrives as status 0xA0 with the same note identity and pressure 0–127.
- The production binding preserves the hardware velocity and normalizes it to the framework's 0.0–1.0 callback range (`velocity / 127.0`). Push 1's velocity curve and threshold are hardware settings; they are sent to the controller using the Push 1 configuration SysEx. The extension must not apply a second, undocumented velocity curve to incoming pad events.
- Pad LED palette feedback uses Note On on MIDI channel 1, with the velocity byte as the Push 1 palette index. The alternative RGB SysEx addresses pad indices 0–63, bottom-left first. Production pad feedback is owned by the pinned PadGridImpl/PushColorManager path; the RGB SysEx decoder in the virtual endpoint is protocol coverage, not a second production LED owner.
- Physical coordinate origin is bottom-left: note 36 is (column 0, row 0), and note 99 is (column 7, row 7). The UI's top-to-bottom screen rows must reverse that physical row index.

### Button LED output contract

- Top-row CC 20–27 uses Push 1's four base colors as encoded by the pinned DrivenByMoss 19.2.2 PushColorManager (red 1, orange/amber 7, yellow 13, green 19), plus 3 for bright and 1/2 for slow/fast blink. The static Device selector row must not emit blink opcodes.
- Second-row CC 102–109 uses the Push 1 RGB palette indices. The same row can also be addressed through the RGB SysEx LED indices 64–71.
- Other monochrome buttons use values 0–6 for off, dim, dim blink, dim fast blink, on, on blink and on fast blink. Button LEDs must be emitted on MIDI channel 1 and follow the active controller context.
- Pad Note messages and button CC messages may share numeric data values, but they are different MIDI message families and must never cross-dispatch.

The reverse-engineered chor.ist table currently lists the green/yellow base indices in the opposite order (green 13, yellow 19). The pinned DrivenByMoss 19.2.2 implementation names and uses 13 as yellow and 19 as green; this repository preserves that source mapping. Because the external references conflict, the exact optical color for those two first-row indices remains a physical Push 1 qualification item rather than something the virtual bench can certify.

These are digital protocol values. Actual LED brightness, optical color and hardware firmware timing still require physical Push 1 qualification.

The LCD SysEx frame is:

`F0 47 7F 15 [row] 00 45 00 [68 data bytes] F7`

The row selector is `18`, `19`, `1A`, or `1B`. Each complete frame is 77 bytes: 8 header bytes, 68 seven-bit character bytes, and the `F7` terminator. Each row is sent independently. The payload must remain in the seven-bit MIDI data range.

References:
- [Push 1 LCD SysEx investigation](https://forum.ableton.com/viewtopic.php?t=193744)
- [Push MIDI message reference](https://chor.ist/push/midi.html)
- [Push 1 LED palette and CC mapping investigation](https://pushmod.blogspot.com/2014/05/the-ableton-push-is-definitely-some.html)
- [Ableton — Push User Mode and MIDI ports](https://help.ableton.com/en-us/articles/209071249-Push-User-Mode-for-custom-MIDI-mappings)

## Directional navigation: Push 1 / Ableton parity without command collisions

Ableton documents the four arrows as context-sensitive navigation. In Note workflow, Left/Right move between tracks; Up/Down move by one scene, with workflow-dependent clip/scene launch behavior. In Session workflow, Left/Right move one track and Up/Down one scene; Shift expands the horizontal or vertical movement to an eight-track/eight-scene block.

PUSHdriver routes each physical arrow exactly once through `PushCursorCommand`. Its modifier semantics follow Ableton's documented Push 1 navigation contract in every mode:

- Left/Right without Shift select the previous/next item in the active mode. In Track mode this selects the adjacent track; in Device, Browser, parameter-bank and sequencer modes it delegates single-item navigation to that mode.
- Shift+Left/Right select the previous/next item-bank page (normally eight items/tracks).
- Up/Down without Shift scroll one scene at a time.
- Shift+Up/Down select the previous/next scene-bank page (normally eight scenes).
- Scene Play retains its larger 64-scene bank: without Shift it moves one scene, and with Shift it advances one 64-scene bank page. The normal Session bank retains its eight-scene page.
- Up/Down do not launch clips or scenes. This is intentionally non-destructive in Bitwig and avoids turning navigation into an unexpected transport action.

Arrow LED availability is calculated using exactly the same single-item/page rules as execution, preventing a lit arrow from advertising an unavailable action. The implementation uses the existing command dispatcher and API-17-compatible DrivenByMoss mode/scene interfaces; it introduces no MIDI message IDs, new button bindings, or parallel event loop.

## Second-row startup state

The Push 1's second row is its state-control row. PUSHdriver explicitly initializes this row to **Mute** at startup using the Bitwig-4.3-compatible `PushConfiguration.TrackState.MUTE` setting. This backports the later upstream Push 1 fix without importing newer Push 2/3 lock-state APIs. It prevents the second row from starting in the unset state and accidentally exposing the newer controller-generation behavior.

Reference:
- [Ableton — Using Push 1, Note and Session navigation](https://www.ableton.com/en/live-manual/12/using-push-1/)

## New button: Ableton workflow adapted safely to Bitwig

Ableton's Push 1 New button stops the selected clip and prepares a new recording. In Scene Workflow, Live can also copy the other playing clips into a new scene; holding Record while pressing New on an armed MIDI track invokes Capture MIDI.

The inherited DrivenByMoss 19.2.2 `NewCommand` already owns the dedicated `ButtonID.NEW` / `PUSH_BUTTON_NEW` binding. It creates and starts a note clip in the first available slot at or after the selected slot. A normal press enables overdub; Shift+New creates the clip without enabling overdub. Before this PUSHdriver change, it did not stop the cursor track's currently playing clip.

PUSHdriver now keeps that single native button binding and wraps the upstream command with `PushNewCommand`:

1. Resolve the cursor track and find an available slot before changing playback.
2. If no track or free slot exists, delegate to the upstream command so its existing user notification is preserved; playback is not changed.
3. If the selected slot is a playing Launcher clip, stop that cursor track before creating the new clip. If no selected Launcher clip is playing, skip the preliminary stop; the normal new-clip launch behavior still applies.
4. Create and start the new note clip using the upstream clip-length and overdub behavior.
5. Preserve Shift+New's no-overdub behavior and leave Record, Duplicate, Play, and all other button bindings untouched.

This deliberately scopes New to the cursor track. PUSHdriver does not automatically duplicate clips from other tracks into a new scene: that cross-track operation is not required to prepare a new Bitwig clip and could alter a playing arrangement unexpectedly. The Ableton-specific Record+New Capture MIDI chord is also not introduced, so the existing Record and Shift command paths remain collision-free.

## Architecture decisions in PUSHdriver

### Dedicated engine: justified

`Push1DisplayProtocol` owns the conversion from one logical LCD row to a complete Push 1 SysEx frame. `Push1DisplayLayout` is the shared geometry contract for the four physical LCD modules, 17-character blocks and alternating 9/8-character cells; production display composition and the virtual device use the same mapping. It enforces:

1. valid row indexes (0–3);
2. exactly 68 characters per row;
3. seven-bit-safe payload bytes (unsupported Unicode is replaced with `?`);
4. correct row-specific SysEx header and `F7` termination.

This separates hardware framing from display composition. `Push1Display` continues to own the existing four-row/eight-cell layout, value bars, menus, notifications, and character presentation. The shared `AbstractTextDisplay` continues to suppress unchanged rows, so the new engine does not add redundant MIDI traffic or a competing render loop.

### Additional engines: not justified

- **Pads and LEDs:** the existing Push colour manager, pad views, and MIDI mappings already own these responsibilities. A parallel LED engine would duplicate state and risk cross-mode colour regressions.
- **Sequencing:** the existing session, drum, note, and polyphonic sequencer views already own the relevant musical state and Bitwig interactions. A new sequencer engine would duplicate the framework's model.
- **Transport, device and mixer control:** these already flow through the DrivenByMoss controller model and Bitwig API adapter. No second control dispatcher is added.

The result is one isolated LCD protocol boundary, not an unnecessary stack of overlapping engines.

## Bitwig compatibility boundary

The build remains pinned to Bitwig Extension API 17 and Java 17. The Push 1 uses the MIDI adapter; Push 2 USB/HID display code is excluded. The source-to-class package verifier and the LCD protocol regression tests run in CI.

A successful build proves compilation, packaging, and the deterministic protocol checks. It does **not** prove physical LCD appearance, USB port naming on every operating system, pad velocity/pressure calibration, or timing on a real Push 1. Those require a hardware session with Bitwig Studio 4.3.10.


## In/Out controls and Browser navigation


**Browser mapping:** PUSHdriver maps In (CC 62) to shift the seven-column filter viewport one visible column to the right and Out (CC 63) one column to the left. The selected content type is unchanged. This matches the documented Push 1 Browser control contract; Shift+Left/Right handle Browser content-type paging.

The physical In and Out buttons are CC 62 and CC 63 respectively. In Device
mode, In (CC 62) selects the next device and Out (CC 63) selects the previous
device. When the parameter-page selector is active, the same controls select
the next and previous parameter pages respectively. These mappings are
covered by the production `DeviceParamsMode` runtime scenario.

Browser navigation keeps viewport movement and content-type paging separate:

- In/Out shift the seven-column filter viewport right/left, skipping hidden
  columns and clamping at both ends without changing the selected content type.
- Left/Right arrows page to the previous/next Browser content type when Shift
  is held.
- The eight top-row buttons select the previous item in their corresponding
  visible filter columns; the eight bottom-row buttons select the next item.
- Touching an encoder selects its filter column; turning that encoder moves
  the selected item in that column.
- The eighth top/bottom row buttons navigate the results list. The selected
  filter/result state is shown on the Push 1 LCD, and LED availability follows
  the existence of the corresponding filter column.

The virtual runtime now exercises these Browser operations against a
stateful API-17 `IBrowser` model, including filter/result selection,
viewport shifting, Shift+Left/Right content-type paging, the LCD selection marker and filter-button LED state.
Rack-chain navigation remains inactive because API 17 does not expose a
reliable selected-chain cursor for safe previous/next navigation. No MIDI
IDs or alternate controller dispatcher are introduced.

## Device mode: physical row assignment and color language

Device mode deliberately assigns the two physical button rows according to
their LED capabilities:

- **ROW1 / CC 20–27 — below the LCD:** the RGB row carries the eight Device
  actions, in order: On (green), Parameters (cyan), Expanded (blue), Chains
  (orchid/violet), Banks (yellow), Pin Device (magenta), Window (white), and
  Up (red). Each action has its own hue; stateful actions use the dim/bright
  intensity of that hue. Up remains red as a hierarchy action.
- **ROW2 / CC 102–109 — above the LCD:** the static CC row selects the eight
  visible devices or parameter pages. Existing entries use dim green and the
  selected entry uses bright green; unavailable entries are off. This row
  uses only the first-row static palette. Never send PUSH1_COLOR2_* RGB
  indices to ROW2: several overlapping values are blink commands.
- **Device Chains:** chain selectors also use ROW2's static green/off
  feedback. The inherited Device actions remain on ROW1's RGB palette.
- **LCD:** the first text row labels the selector row above the display; the
  two middle rows show parameter names and values; the last row labels the
  eight action buttons below the display. Device/page selection and the
  action legends therefore follow the new physical positions.

The virtual runtime checks the two physical row assignments, all eight
distinct action hues, and the static-only selector feedback. These are native
Push 1 palette indices; no Push 2 palette or custom RGB SysEx is used.


## Interactive virtual Push 1 simulator

The repository includes an optional desktop surface backed by the production
controller runtime. Build the extension, then run:

```sh
python3 scripts/test_push1_extension.py --gui
```

The GUI simulates pads, pressure/aftertouch, momentary buttons and Shift,
eleven encoder rotations and touch states, Ribbon contact/position, all four
LCD modules and LED feedback. Its MIDI monitor shows the messages sent by the
virtual hardware and the responses produced by PUSHdriver. The GUI is optional
and is not opened by headless CI.

The Bitwig host and model remain deterministic API-17 test proxies. This
simulator is not an OS MIDI loopback driver and cannot be selected as a
hardware MIDI port in a separate Bitwig process.
