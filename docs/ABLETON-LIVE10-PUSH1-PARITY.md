# Push 1 / Live 10 functional parity audit

**Baseline:** PUSHdriver `custom` at `bbd8b6108b423a23bd681422b4a6b93e22548e38`  
**Target:** original Ableton Push 1, Bitwig Studio 4.3.10, Controller Extension API 17, Java 17  
**Upstream pin:** DrivenByMoss 19.2.2, `013620c1330cdcf896e96ef8fdc8a2123e4fce6a`

## Purpose and evidence rules

This document complements, and does not replace, `FEATURE-TRACEABILITY.md`,
`BITWIG-4.3.10-API17-CAPABILITY-AUDIT.md` and
`VIRTUAL-PUSH1-COVERAGE.md`. It expands the crosswalk to the requested Push 1
functional surface, including Live 10 workflows and Push-specific controls.

Statuses are deliberately separate:

- **Production source assembled**: the pinned upstream Push controller tree is
  copied by `scripts/prepare_push1.py`; this alone is not proof of working
  host behavior.
- **Covered in virtual CI**: the existing feature crosswalk or coverage matrix
  identifies a production-path scenario. This proves only the modeled
  controller/API-17 contract.
- **Partial / conditional**: the documented behavior exists only for a
  subset, a capability, or a specific device topology.
- **Not yet traceably verified**: the upstream source is included, but the
  current project evidence does not establish a complete PUSHdriver
  production-path regression for the full behavior.
- **External qualification**: requires Bitwig Studio 4.3.10 and/or original
  Push 1 hardware.

No item is called Live 10 parity merely because a class or menu exists.

## Source and assembly findings

1. `UPSTREAM.md` pins DrivenByMoss 19.2.2 at commit
   `013620c1330cdcf896e96ef8fdc8a2123e4fce6a`, under LGPL-3.0.
2. `scripts/prepare_push1.py` verifies that exact submodule commit and copies
   the complete upstream `framework`, Bitwig framework, Push extension
   adapter, and Push controller source trees before applying project-owned
   Push 1 patches. Push 2 display/HID and unrelated USB-HID adapter paths are
   removed from the assembled product.
3. The pinned Push source tree contains dedicated Push 1 implementations for
   Drum4, Drum8, Drum64, Piano, Chords, Poly Sequencer, Program Change,
   Raindrops, Classic Sequencer, Note Repeat, Fixed Length, Groove,
   Quantize, Automation, Session, Device, Browser, Track, Clip, Crossfade,
   Master and User workflows.
4. The project-owned overrides and deterministic tests are authoritative
   for PUSHdriver-specific behavior. Upstream source presence is not treated
   as a substitute for regression evidence.
5. The current CI evidence is a Java 17 build/package plus virtual Push/API-17
   proxy tests on Linux and Intel macOS. It is not a live-host or hardware test.

## Functional crosswalk

| Push 1 area | Live 10 / hardware intent | DrivenByMoss reference | PUSHdriver evidence at baseline | Next acceptance gate |
|---|---|---|---|---|
| Session grid | Launch clips/scenes; select without launch; navigate track/scene banks; stop clips | SessionMode, SessionView, session commands | Covered in virtual CI for tested clip/scene launch, selection, duplication/deletion, stop and bank limits | Live launch quantization, recording and scene-follow behavior |
| Note / Piano | Real-time 8×8 note playing; octave and scale layouts; velocity and pressure | NoteMode, PianoView, PlayView, ChordsView | Note/scale mapping and Chords 2 root-octave behavior covered; exact analog pad response is external | Test all note layouts, per-track state retention and live instrument routing |
| Scale | Root, scale, in-key mapping and fixed layout behavior | ScalesMode, ScaleLayoutMode | Scale mapping has production-path tests; full preference/layout combinations are not separately certified | Exhaustive scale/root/layout and octave boundary regression |
| Drum / Drum 4 / Drum 8 / Drum 64 | Real-time drum-pad playing; 4-lane/8-lane step entry; 64-pad bank browsing; mute/solo/delete/select; loop and note-repeat gestures; visual state feedback | DrumView, Drum4View, Drum8View, Drum64View, AbstractDrumLaneView, AbstractDrum64View | Drum4/Drum8 lane-step coordinates and Drum64 4×4 block addresses are regression-tested. Drum64 bank navigation advances 16 pads per octave page; the LCD range now derives from the actual mapped MIDI offset, not a 64-note jump. Invalid physical notes are rejected before indexing pad state. | Live-host validation of real Drum Machine pad names/colors, muted/solo states, sample loading, timing and physical pad response |
| Classic step sequencer | Insert/delete steps; velocity; note length; page and resolution; playhead; mute/solo | SequencerView, AbstractSequencerView | Covered for tested insertion/edit, duration, resolution, clip bounds and playhead/page-follow | Add explicit per-step velocity, mute/solo, triplet and long-clip regression where not already covered |
| Poly sequencer | Multi-note steps, persistent note selection, note removal and duration editing | PolySequencerView, AbstractPolySequencerView | Covered for persistent 32-note selection, additive steps and duration editing | Live note audition/recording and observer lifecycle qualification |
| Raindrops | Alternative generative/visual note layout supplied by the Push controller implementation | RaindropsView | Generic all-view runtime coverage plus a dedicated production-view regression: reject notes outside MIDI 36–99 and velocities outside 1–127 before clip mutation; confirm a valid first pad clears only its mapped row and writes the mapped note into the clip | Live-host qualification remains necessary for clip timing, resolution and playback behavior |
| Program Change | Select/send program changes from the pad view | PrgChangeView | Dedicated virtual production-path regression now checks first/last pads in bank 0, Scene2 bank-select CC32, re-assertion of the current program, and the alternate bank's first program | Verify behavior against a real external MIDI instrument/device and confirm bank semantics with intended hardware/software |
| Note Repeat / Fill | Retrigger held pads at rhythmic rates; configure period/length; momentary/latched behavior and Fill shortcut | NoteRepeatMode, NoteRepeatSceneHelper, FillModeNoteRepeatCommand | Virtual production-path tests now cover a Note Repeat service appearing after startup, active/inactive toggle, period and gate-length propagation, latch, pressure velocity, free-running, shuffle, and Select+Repeat Fill Mode on/off | Live-host qualification of actual note retrigger timing, gate, latch, pressure velocity and fill scheduling; track-state retention remains open |
| Accent | Force or configure fixed velocity for live/sequence entry | AccentMode, AccentCommand | Source included; complete velocity-path parity is not separately stated in the current crosswalk | Verify note velocity on play, step entry and repeat, including press/hold release |
| Fixed Length / New Clip | Select persistent default clip length and create a clip with one-shot temporary length | FixedMode, FixedLengthCommand, TemporaryNewCommand | **Covered in virtual CI:** PUSHdriver's physical-row correction is tested end-to-end: ROW1 creates clips at all eight temporary durations (1, 2, 4, 8, 16, 32, 64, 128 quarter-note beats in 4/4); ROW2 selects each of the eight persistent default lengths; temporary creation does not alter the stored default | Live validation of the Push LCD/button alignment, Bitwig's created clip loop bounds and behavior under non-4/4 meters; empty-slot behavior remains covered by the separate New command tests |
| Quantize / Record Quantize | Quantize selected clip/individual drum; choose grid/amount; record quantization | QuantizeMode, PushQuantizeCommand | QuantizeMode is patched in assembly; API-17 capability audit covers tested transport/clip paths but not complete Live parity | Confirm exact supported API-17 note-clip quantize operations; test grid, amount, record quantize and unsupported capability |
| Groove / Swing | Apply groove/swing to clips or repeated notes | GrooveMode and note-repeat controls | Source included; current feature matrix does not certify full groove pool/edit workflow | Determine API-17 groove model exposure; document any Bitwig master-groove mismatch and test only supported semantics |
| Automation | Toggle automation write; launcher automation; reset overrides; choose automation mode | PushAutomationCommand, AutomationSelectionMode | Upstream Push source is included; current project crosswalk does not prove the full command/gesture matrix | Trace each gesture to API-17 transport/automation methods and add virtual tests for available states |
| Transport | Play/stop, record, repeat, Fill, punch in/out, overdub, metronome, tap tempo | PushControllerSetup and Push trigger commands | Play/stop/record, launcher overdub, metronome and Select+Repeat Fill Mode on/off covered; full gesture parity remains conditional | Test double-tap, punch, tap tempo, metronome settings and transport edge states |
| Clip editing | Edit clip play range and loop bounds; enable loop/shuffle; adjust accent; pin Launcher note clips and choose clip color when supported; duplicate and quantize content | ClipMode, ClipCommand, DoubleCommand, PushQuantizeCommand | Launcher ClipMode remains covered by the existing API-17 virtual scenarios. Push 1 Shift+CLIP now toggles the note editor between the selected Arranger clip cursor and the Launcher cursor; empty Arranger selections are rejected. The Arranger clip adapter supports note-step editing and common clip properties; pinning remains Launcher-only. | Live qualification of selected-clip tracking, note writes, loop/play-range semantics and quantize timing in Bitwig 4.3.10 |
| Arrangement note editing | Edit the notes of the clip selected on the linear Arranger timeline using Push sequencer gestures | API 17 `ControllerHost.createArrangerCursorClip`; project-owned `CursorClipImpl` Arranger adapter; Push 1 Shift+CLIP context switch | New API-17 Arranger cursor is created during extension initialization. All ten selectable Push play layouts (Play, Chords, Piano, Drum64, Classic Sequencer, Poly Sequencer, Raindrops, Drum, Drum4 and Drum8) remain available while Arranger editing is active. The six step-entry layouts (Classic Sequencer, Poly Sequencer, Raindrops, Drum, Drum4 and Drum8) route note edits to the selected Arranger cursor clip. Empty/non-note selections are refused; Session/Launcher remains the default. | Live-host qualification required for selection-following and note writes. API 17 does not provide a general Push-accessible Arranger clip bank/timeline editing surface here; creating, moving, trimming, splitting and deleting Arranger timeline clips remain out of scope. |\n| Track / mixer | Track select, mute, solo, stop, volume, pan, sends, crossfader | TrackMode, VolumeMode, PanMode, SendMode, CrossfadeMode, TrackDetailsMode | Track banking, volume/pan/send and transport covered in virtual tests | Verify send pages, send enable/disable, crossfader assignment and track hierarchy in live projects |
| Master | Master volume/pan, cue volume/mix, mute/solo/arm, audio-engine toggle, project navigation and Load/Save | MasterMode, MastertrackCommand | **Covered in virtual CI:** physical MASTER command activates MasterMode; master volume/pan and API-17 cue volume/mix parameters respond to encoders; cue encoders bind to EmptyParameter when CUE_VOLUME is unavailable; touch and Delete+touch reset paths, engine toggle, previous/next project, mute/solo row action, Record+ROW1 arm, ROW2 Load and Save are asserted | Live qualification of actual Bitwig master/cue parameter response, engine switching, project switching and master mute/solo semantics; no Ableton-only master section is fabricated |
| Device / layers / chains | Device selection, parameter banks, enable, layer navigation, chain selection | DeviceParamsMode, DeviceChainsMode, DeviceLayer* modes | Parameter pages and named FX-slot selection/navigation have virtual coverage; other actions are capability-dependent | Live validation for dynamic device graphs, layer topology and plug-in windows |
| Browser | Filter columns, results, preset load/replace, preview, navigation | DeviceBrowserMode | Filter/result navigation, boundaries, reset and preview capability covered in virtual CI | Live catalogue, content types, loading and preview timing |
| User mode / hardware setup | User remapping mode and Push hardware preferences | UserMode, SetupMode, ConfigurationMode | Source and settings paths are present; hardware preference parity is not exhaustively certified | Verify persistent preferences and actual Push 1 pad sensitivity/threshold behavior |
| LCD / LEDs | Four LCD modules, glyphs, contextual labels, pad/button colors and state feedback | Push1Display, PushColorManager, PushControlSurface | 4×68 LCD protocol, glyphs, RGB feedback and palette guards covered virtually | Physical readability, brightness, firmware and display timing |
| Touchstrip / footswitches | Pitch bend/CC/ribbon and sustain/assignable footswitches | TouchstripCommand, controller bindings | Protocol and selected footswitch paths modeled; physical sensor response external | Verify pitch-bend range, CC mode, ribbon endpoints, footswitch 1/2 assignments on hardware |

## 8×8 matrix: usage scenarios

The 64 physical pads are not one interchangeable drum layout. The selected
view changes the meaning of the same coordinate, so the view identity must
remain visible on the LCD and the LED feedback must follow the active model.

| Mode | Matrix partition | Primary scenario | Expected feedback |
|---|---|---|---|
| Drum (hybrid) | Bottom-left 4×4: live pad play; bottom-right 4×4: loop/measure selector; upper 8×4: 32-step sequencer | Audition a 16-sound slice, set loop length and enter a longer pattern without changing views | Pad velocity/pressed state; loop selection; step content, playhead and recording state |
| Drum 4 | Four lanes across the two 4-row halves; 16 steps per lane | Program a small kit with longer rhythmic phrases and compare the two 8-step halves | Lane sound colors, step start/continuation/mute, selected and playing-step feedback |
| Drum 8 | Eight lanes × eight steps | Program an eight-sound kit with a compact one-bar pattern | Per-lane drum colors and step state/velocity feedback |
| Drum64 | Four 4×4 banks on the full 8×8 grid; 64 playable notes | Perform or select sounds across a larger drum device without entering step mode | Selected/pressed/playing/muted/solo state and the actual MIDI note range for the current 16-pad bank page |

Coordinate contracts used by the virtual tests:

- Drum4: (lane=drumOffset+(y\bmod4)),
  (step=8(1-\lfloor y/4\rfloor)+x).
- Drum8: (lane=drumOffset+y), (step=x).
- Drum64: (padIndex=16(2\lfloor x/4\rfloor+\lfloor y/4\rfloor)
  +4(y\bmod4)+(x\bmod4)), with (midiNote=36+16o+padIndex).
- Drum hybrid: the lower-left and lower-right quadrants are not sequencer
  lanes; only the upper four rows are the 32-step area.

Use Select, Mute, Solo, Delete, Repeat and Accent as modifiers only in the
view that owns the corresponding pad region. A physical note outside MIDI
36–99 must be rejected before it can address the 8×8 matrix or mutate a clip.
The virtual suite covers address bounds and selected lane/step mappings;
physical pad sensitivity, exact device colors and audio timing remain external
qualification items.

## API 17 adaptation rules

- Bitwig is not Live: a Push gesture is reproduced only when the corresponding
  Bitwig API-17 model operation exists and has equivalent semantics.
- Do not claim Ableton's groove-pool, automation, clip-loop, punch, device
  hierarchy or browser semantics unless an exact API-17 call path and
  production-path regression exist.
- For unsupported host functions, retain the hardware interaction where
  useful only if it can produce a truthful, non-destructive alternative;
  otherwise show unavailable feedback and document the limitation.
- Do not emulate an Ableton function by silently changing unrelated Bitwig
  state.
- Any asynchronous API call must be checked for callback timing, stale
  cursor/bank state and controller deactivation. The existing Poly Sequencer
  observer-lifecycle limitation remains open because the pinned API-17 surface
  does not expose a matching unregister operation.

## Required next development slices

1. Drum4 and Drum8 now have dedicated production-view note-clip coordinate
   regressions; Program Change has a dedicated MIDI-output assertion for
   bank/program boundaries. Raindrops has a dedicated clip-write and
   invalid-input regression. Remaining drum work is live-host validation of
   timing, loop selection and real drum-device behavior.
2. Complete the remaining Record Quantize grid/note-length actions,
   Groove rate/accent parameters and Accent velocity-encoder behavior.
   Live-host qualify automation-envelope recording, Groove timing, Note Repeat
   scheduling, and Clip/Master semantics already covered by virtual tests.
3. Extend the API-17 test collaborators to fail fast on unmodelled calls
   exercised by these scenarios; do not describe this as full API emulation.
4. Keep each newly covered feature in `FEATURE-TRACEABILITY.md` and
   `VIRTUAL-PUSH1-COVERAGE.md`, with explicit virtual/live/hardware labels.
5. Run the existing full quality gate and require live Bitwig 4.3.10 + original
   Push 1 acceptance before declaring hardware qualification.

## References

- [Ableton Live 10 French manual (PDF)](https://cdn-resources.ableton.com/resources/e7/8d/e78d96b8-b50a-4d12-ba48-c51778baf7b2/l10manual_fr.pdf)
- [Ableton Push 1 reference chapter](https://www.ableton.com/fr/manual/using-push-1/)
- [Ableton Push User Manual landing page](https://help.ableton.com/hc/en-us/articles/206328564-Push-User-Manual)
- [DrivenByMoss Push documentation](https://github.com/git-moss/DrivenByMoss-Documentation/blob/master/Ableton/Ableton-Push.md)
- [DrivenByMoss pinned source revision](https://github.com/git-moss/DrivenByMoss/tree/013620c1330cdcf896e96ef8fdc8a2123e4fce6a)
- [Bitwig Controller Extensions](https://github.com/bitwig/bitwig-extensions)
- [PUSHdriver API-17 capability audit](BITWIG-4.3.10-API17-CAPABILITY-AUDIT.md)
- [PUSHdriver feature traceability](FEATURE-TRACEABILITY.md)
- [PUSHdriver virtual coverage](VIRTUAL-PUSH1-COVERAGE.md)
