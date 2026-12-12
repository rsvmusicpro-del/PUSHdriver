# Bitwig Studio 4.3.10 / Extension API 17 capability audit

## Scope and method

This audit is for the original Ableton Push 1, Bitwig Studio 4.3.10, Extension API 17, Java 17 and the pinned DrivenByMoss 19.2.2 source. It evaluates controller workflows, not every public API symbol: Extension API 17 is a host integration surface, and many APIs (for example unrelated controller hardware, USB/HID devices or application features with no useful Push 1 interaction) are not meaningful PUSHdriver features.

Evidence is limited to the pinned source assembly, project overrides, production setup, virtual API-17 collaborators, package verifier and CI coverage. A passing proxy test proves the tested controller-side contract; it does not prove every behavior of a live Bitwig 4.3.10 process.

The user-manual feature crosswalk, including the distinction between tested Device Chains activation and unsupported selected-chain cursor navigation, is maintained in [FEATURE-TRACEABILITY.md](FEATURE-TRACEABILITY.md).

## API 17 completeness boundary

**This is a controller-workflow compatibility audit, not a complete implementation or conformance test of every public Extension API 17 method.** The virtual runtime creates dynamic proxies for selected host/model interfaces. Methods explicitly used by a scenario have stateful behavior; unhandled proxy methods may return Java default values (`null`, `false`, zero or a no-op). The default capability profile advertises the API capability enum, with focused tests disabling selected capabilities. Callback delivery is a deterministic test queue, not Bitwig's real scheduler or threading model.

Consequently, a passing run establishes that the listed PUSHdriver production paths work against the modeled API-17 contracts. It does not establish that every API-17 interface, overload, callback ordering, error condition, bank lifecycle or optional capability has been implemented or exercised. Linux and Intel macOS CI run the same proxy-backed scenarios; they are two build-platform checks, not two independent Bitwig host implementations. APIs with no Push 1 production call path are intentionally outside the feature scope.

For every newly introduced API-17 call path, the acceptance work should identify the exact interface and method signature, model supported and unsupported capability cases, test null/empty/stale results and delayed callbacks where applicable, and add a live-host qualification when semantics depend on Bitwig internals. A complete API-symbol inventory and fail-fast handling for unmodeled calls remain future work; the current bench must not be described as API 17-complete.

The separate [API-17 simulator completeness plan](BITWIG-API17-SIMULATOR-COMPLETENESS.md) distinguishes the exact-JAR surface inventory from behavioral simulation. In particular, the current runtime proxy still has generic Java-default fallbacks; its tested scenarios are not a complete Bitwig API emulator.

## Capability matrix

| API / workflow domain | PUSHdriver status | Evidence in this repository | Remaining qualification |
|---|---|---|---|
| Extension lifecycle and registration | Implemented | Push 1-only extension definition, service registration and package checks in `scripts/verify_push1.py` | Load once in the actual Bitwig 4.3.10 process |
| MIDI input/output | Implemented | API-17 `IMidiInput` / `IMidiOutput` adapter tests; CC, note, aftertouch, pitch bend and SysEx; channel 0/15 and String/byte-array SysEx | Native OS port discovery, hot-plug and physical USB-MIDI |
| Hardware surface and feedback | Implemented for Push 1 protocol | Buttons, pads, pressure, encoders/touch, ribbon, footswitches, LEDs/RGB SysEx and four-row LCD SysEx; exhaustive finite protocol-domain tests | Physical sensor curves, electrical timing, firmware quirks, brightness and LCD glass |
| Transport | Implemented | Play/stop, record, launcher overdub, metronome and metronome ticks in stateful runtime tests | Live transport scheduling and project-specific behavior |
| Track, cursor device and parameters | Implemented for tested workflows | Track/device navigation, parameter pages, volume/pan/send controls, reset gestures and empty-slot guards | Full device graph and plug-in-specific parameter behavior in a live host |
| Browser | Implemented for tested workflows | Filter columns/items, results, row selectors, encoders, touch, In/Out viewport movement, boundaries and empty/short banks | Live browser catalogue, host refresh timing and installed plug-in content |
| Clip launcher, scenes and banks | Implemented for tested workflows | Session clip launch/copy/delete/stop, scene launch/select, track/scene bank boundaries and New Clip with all eight Fixed Length choices | Actual quantization, launch timing and arrangement/launcher interactions |
| Note clips, scales and sequencer | Implemented for tested workflows | Classic and Poly sequencer, scale mapping, multi-note steps, duration gestures, page-follow, playhead and clip-page bounds | Live note scheduling, external MIDI recording and project-specific clip state |
| Arranger selected-clip note editing | Implemented in PUSHdriver production path; live-host qualification pending | API-17 `ControllerHost.createArrangerCursorClip(cols, rows)` is initialized in `ModelImpl`; the shared note-clip adapter wraps the returned `Clip`; Push 1 Shift+CLIP routes the existing sequencer/drum note views to the selected Arranger cursor when it exists | Verify selected-clip tracking and note writes in Bitwig 4.3.10. API 17 does not give this implementation a browsable Arranger clip bank or direct timeline clip create/move/trim/split/delete operations. Launcher editing remains the default. |
| Clip properties and commands | Implemented for tested API-17 workflows | ClipMode play start/end, loop start/length, loop/shuffle, accent, fine adjustment, accent reset, note-clip pin/color selection; DOUBLE duplicates clip content and QUANTIZE applies the configured amount | Live loop/play-range boundaries, color/pinning behavior and actual quantize timing in Bitwig 4.3.10 |
| Clip properties and commands | Implemented for tested API-17 workflows | ClipMode play start/end, loop start/length, loop/shuffle, accent, fine adjustment, accent reset, note-clip pin/color selection; DOUBLE duplicates clip content and QUANTIZE applies the configured amount | Live loop/play-range boundaries, color/pinning behavior and actual quantize timing in Bitwig 4.3.10 |
| Drum devices and pads | Implemented for tested workflows | Drum/Drum64 pad mapping, drum sequencer row insertion, null/empty layer safety and grid rendering | Real plug-in drum-pad layouts and device-specific behavior |
| Master mixer and project controls | Implemented for tested API-17 workflows | Master volume/pan, capability-gated cue volume/mix, encoder touch/reset, mute/solo/record-arm, audio-engine toggle, project previous/next and Load/Save actions | Live confirmation of parameter semantics, project dialog behavior and actual save/load operations |
| Master mixer and project controls | Implemented for tested API-17 workflows | Master volume/pan, capability-gated cue volume/mix, encoder touch/reset, mute/solo/record-arm, audio-engine toggle, project previous/next and Load/Save actions | Live confirmation of parameter semantics, project dialog behavior and actual save/load operations |
| Display and user feedback | Implemented for Push 1 LCD | 4 × 68 logical characters, four 17-character modules, glyph preservation, cell fitting, ellipsis, notifications and bounded value/pan bars | Physical LCD readability and firmware rendering |
| Rack/FX-slot cursor navigation | Implemented in the Push controller path; virtual regression covered | The upstream API-17 adapter selects the first device in a named slot with `CursorDevice.selectFirstInSlot`; its cursor-owned sibling bank is then used by Device Params navigation. The runtime regression now checks the delayed bank refresh and next/previous navigation inside the selected slot | The virtual collaborator models the API cursor/bank contract. Confirm dynamic slot topology and plugin-specific behavior in a live Bitwig 4.3.10 project |
| Push 2 USB/HID and display | Out of scope | Explicitly removed from the Push 1 package; verifier rejects Push 2 code | Not a missing Push 1 feature |
| Non-Push controllers and unrelated USB/HID APIs | Out of scope | Source assembly retains only the Push 1 controller entry point and required runtime classes | Not applicable |
| Live Bitwig host / physical hardware qualification | Not automated | CI uses deterministic API-17 host/model proxies and a virtual MIDI device | Requires Bitwig Studio 4.3.10 and original Push 1 hardware |

## Findings

1. **The API version is not the extension's feature ceiling.** API 17 is the compatibility contract. PUSHdriver can use any controller-relevant API-17 capability that is supported by the pinned framework, has a single clear owner, and can be verified against a real production call path.
2. **The implemented Push 1 workflow surface is already broad.** The current bench covers transport, mixer controls, browser, devices, Session/Scene Play, Fixed Length, ClipMode and Master controls, note/drum/sequencer views, firmware inquiry, LEDs and LCD. Most of these are inherited DrivenByMoss workflows adapted and tested for this target, not newly invented PUSHdriver features.
3. **Rack/FX-slot navigation now has an explicit controller-side regression.** The inherited Device Chains mode selects a named slot; the API-17 cursor's sibling-device bank is then exercised for next/previous navigation. This proves the production controller path against the deterministic collaborator, not every live host/plugin topology.
4. **No other additional Push 1 feature was proven missing by this source audit.** Adding speculative controls would risk changing established Push mappings or duplicating framework ownership. A live Bitwig/Push qualification may reveal host-specific gaps that the virtual model cannot prove.
5. **The coverage inventory had one stale statement:** it said the Raindrops view was removed, while the assembly script retains it and the package verifier requires its class and Note-menu registration. The coverage document has been corrected to match the executable package contract.

## Acceptance and release boundary

The source-level acceptance gate remains `python3 scripts/run_virtual_push1.py --fuzz-actions=256 --fuzz-seeds=16`, followed by the repository's Linux build, Intel macOS validation and aggregate `quality-gate`. The built `PUSHdriver.bwextension` is the release candidate only after those checks pass.

A CI success is not a substitute for one final manual qualification on Bitwig Studio 4.3.10 with an original Push 1: port selection, startup/shutdown, basic transport, Browser/Device navigation, Session clip launch, Note/Drum/Sequencer interaction, LEDs and all four LCD rows. Do not claim that physical qualification from the virtual bench.
