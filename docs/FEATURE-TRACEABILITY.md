# PUSHdriver feature-to-test traceability

This crosswalk checks every user-facing workflow advertised by
[the user manual](PUSHdriver-USER-MANUAL.md) against the production-path
virtual Push 1 coverage and the API-17 capability audit. "Covered" means the
named software behavior is exercised by an automated test; it does not mean
that every Bitwig project/plugin or physical controller behavior is certified.

The broader Live 10 / Push 1 gesture inventory, upstream class crosswalk and
under-traced feature list are maintained in
[ABLETON-LIVE10-PUSH1-PARITY.md](ABLETON-LIVE10-PUSH1-PARITY.md).

## Status definitions

- **Covered in virtual CI** — a production controller path is exercised by the
  virtual Push 1 MIDI device and API-17 host collaborators.
- **Partial / conditional** — only the stated subset or host capability is
  tested; the rest must not be advertised as universally available.
- **Documented only** — explanatory/troubleshooting content, not an extension
  function.
- **External qualification** — requires live Bitwig Studio 4.3.10 or original
  Push 1 hardware and cannot be proven by the virtual bench.

## Manual crosswalk

| Manual section | Advertised function | Evidence and status | Qualification / limitation |
|---|---|---|---|
| 1. Installation and startup | Push 1 extension package, API 17 registration, install/start | **Covered in virtual CI:** package verifier checks API 17, Java 17, Push 1-only entry point, resources and dependencies; Linux and Intel macOS builds publish the extension | **External qualification:** load/unload in the real Bitwig 4.3.10 process and native MIDI port discovery |
| 2. Physical controls | 64 pads, buttons, Shift/modifiers, 11 encoders/touch, ribbon, footswitches, LEDs and LCD | **Covered in virtual CI:** exhaustive digital MIDI identities/ranges and LCD/RGB protocol model | **External qualification:** analog velocity/pressure curves, physical timing, USB, brightness and LCD appearance |
| 3. Navigation | Arrows, Shift paging, In/Out context navigation, boundary LEDs | **Covered in virtual CI:** production bindings for Device, Session, Browser and sequencer navigation; Browser viewport clamps; device/scene/track/page boundaries | The mapping is Bitwig/PUSHdriver-specific, not Ableton Live parity; Chains In/Out is intentionally inactive |
| 4. Session and clip management | Clip/scene launch, New Clip with temporary Fixed Length, ClipMode play/loop editing, clip double, quantize, color and pin | **Covered in virtual CI:** Session/Scene Play and New Clip; all eight Fixed Length ROW1/ROW2 choices; ClipMode play start/end, loop start/length, loop/shuffle, accent, Shift fine adjustment, Delete+touch accent reset, note-clip pin and color-view activation; DOUBLE duplicates content and QUANTIZE applies the configured amount | **External qualification:** Bitwig loop/play-range and quantize timing, clip color/pin behavior, scheduler and real clip playback/recording |
| 5. Tracks, mixer and transport | Track selection, track volume/pan/send/mute, master volume/pan/cue, master mute/solo/arm, audio engine, project navigation and Load/Save, play/stop/record, metronome, footswitch, Automation writing, Accent and Groove | **Covered in virtual CI:** eight independent track encoders; cross-mode Arrangement integration verifies track volume, pan and send encoders plus Master volume remain usable; MasterMode master volume/pan and cue volume/mix; cue capability guard; touch and Delete+touch reset; engine toggle, previous/next project, master mute/solo, Record+ROW1 arm and ROW2 Load/Save; transport and CC64 sustain; Automation arranger/clip-launcher toggles, Delete reset, settings-mode selection and restore, including a production-binding regression while Arrangement note-edit context is active; Accent short/long press behavior; Groove shuffle edit, enable and Delete+touch reset | **External qualification:** actual automation envelope recording and scheduling, live Bitwig Groove parameter availability/timing, fixed-accent velocity response on hardware, real Bitwig master/cue parameter behavior, project switching, load/save dialogs and engine state |
| 6. Device | Device selection, parameter pages, encoder edits, On/section/expanded/chains/devices-parameters/pin/window/up actions | **Partial / conditional:** device and parameter navigation, tested Device row actions, slot guards and capability checks run through production bindings | Each action depends on the selected device and API-17 capability. Do not infer universal support for every device/action from the menu presence |
| 7. Device Chains | Open/close Chains view, parent Up, browse/select chains | **Covered in virtual CI for named FX-slot selection/navigation:** the production mode selects a named slot, waits for the cursor-owned sibling bank refresh, and verifies next/previous device navigation within that slot. This is cursor/device-bank navigation, not Push In/Out navigation | **External qualification:** confirm behavior with real Bitwig 4.3.10 projects and third-party plug-ins, especially dynamic or unusual slot topologies. In/Out remains intentionally inactive; the manual's Up/parent behavior is host-context dependent and is not separately proven end-to-end |
| 8. Browser | Filter columns/items, results, encoder touch/turn, Delete reset, content type, preview | **Covered in virtual CI:** stateful production Browser tests for short/empty/long banks, bounds, viewport paging, reset, result navigation and preview capability | Catalogue contents and host refresh timing require a live Bitwig browser |
| 9. Note and Drum | Note play, velocity/aftertouch, scale/octave, Chords 2 root-up octave voicing, Drum 4/8/64 sequencers, drum pads/banks | **Covered in virtual CI:** production view/pad paths, 64-note grid, scale mapping, Chords 2 root transposition with unchanged scale-derived chord extensions, rejection of invalid pad addresses, Drum 4 lane/step mapping across both halves, Drum 8 mapping across all eight lanes, Drum64 4×4 block addressing and 16-pad bank paging. Drum64 LCD range feedback is tested against the actual mapped MIDI range after octave changes. | **External qualification:** real instrument/drum-device layouts, physical pad response, loop timing, pad mute/solo colors and live instrument note routing |
| 9a. Arrangement note editing | Edit notes in the clip selected on Bitwig Arranger with Push sequencer gestures | **Implemented in the API-17 production path:** `ControllerHost.createArrangerCursorClip` is created during initialization; Push 1 Shift+CLIP switches the existing note views between the selected Arranger clip and Launcher clip. A separate `PinnableCursorClip` on its own pinned `CursorTrack` snapshots clip identity via `CursorClip.selectClip` and `Clip.createEqualsValue`; identity changes cancel deferred writes by generation, clear cached step metadata and reset the page before rebinding. Virtual regression covers the identity/cancellation/cache contracts. A cross-mode composition integration scenario also verifies that Automation and Note Repeat remain operable while the selected Arranger note clip is active. | **External qualification:** confirm cross-context cursor identity notifications and that note writes affect only the intended clip in real Bitwig 4.3.10. This does not expose Arranger timeline clip creation, movement, trimming, splitting or deletion; Session/Launcher remains the default. |\n| 10. Note Repeat and sequencer | Repeat on/off, period/gate length, latch, pressure velocity, free-running, shuffle, Select+Repeat Fill Mode, step insertion/edit, long-press duration and page follow | **Covered in virtual CI:** late-created Note Repeat service binding; active/inactive toggle; period and gate-length propagation; latch, pressure, free-running and shuffle; Fill Mode on/off without changing Repeat state; production Repeat binding remains active in the selected Arranger note-edit context; production sequencer view, clip bounds, duration, page-follow and manual page lock | Live note retrigger timing, gate behavior, pressure response and transport fill scheduling still require Bitwig 4.3.10 qualification |
| 11. Poly Sequencer | Persistent 32-note selection, additive multi-note steps, step inspection/removal and duration edits | **Covered in virtual CI:** production Poly Sequencer with stateful note-clip collaborator and scale mapping | Chord-tone audition and real clip recording require live qualification |
| 12. LCD, LEDs and simulator | Four-row LCD, Push glyphs, LED/RGB feedback and virtual desktop simulator | **Covered in virtual CI:** complete 4×68 logical display, 77-byte row frames, glyphs, RGB addresses and headless Swing construction/paint | Simulator is not an OS MIDI port or a live Bitwig UI |
| 13. Troubleshooting | Diagnostic guidance for MIDI ports, display, Browser, sequencer and modes | **Documented only:** instructions in the manual | Not an extension feature or an automated diagnostic tool |
| 14. Limits and validation | Explanation of software/hardware evidence boundary | **Documented and enforced as a reporting boundary** in the coverage/quality docs | A physical Push 1 and live Bitwig 4.3.10 test remain mandatory before claiming hardware qualification |

## Overall conclusion

The manual's core Push 1 workflows for Session and clip editing, track/master mixer and transport, Browser,
tested Device actions, Note/Drum and both sequencers have production-path
virtual regression coverage. Device actions remain capability-dependent.
Named Device Chains slot selection and next/previous navigation now have a
production-path virtual regression. Live Bitwig/plug-in slot behavior,
native USB-MIDI discovery and physical analog/display fidelity still require
external qualification; no CI result proves those behaviors.

## Source of truth

- [Bitwig 4.3.10 / API 17 capability audit](BITWIG-4.3.10-API17-CAPABILITY-AUDIT.md)
- [API 17 simulator completeness plan](BITWIG-API17-SIMULATOR-COMPLETENESS.md)
- [Virtual Push 1 coverage matrix](VIRTUAL-PUSH1-COVERAGE.md)
- [Development quality gate](DEVELOPMENT-QUALITY-GATE.md)
- [Push 1 behavior contract](PUSH1-BEHAVIOR.md)
- [Mathematical and physical model](MATHEMATICAL-MODEL.md)
- [Pinned upstream source](../UPSTREAM.md)
