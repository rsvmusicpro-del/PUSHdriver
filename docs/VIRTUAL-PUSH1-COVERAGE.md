# Virtual Push 1 validation coverage

This is the acceptance checklist for the software-only Push 1 bench. It separates protocol-level coverage, production-controller integration, the Bitwig host model and behavior that cannot honestly be certified without a running Bitwig host or physical hardware.

## Automatically exercised in CI

| Push 1 surface / contract | Virtual model | Automated coverage | Confidence |
|---|---|---|---|
| 8×8 pad matrix (notes 36–99) | Note On/Off, pressed state | All 64 addresses; every velocity 1–127 and every poly-aftertouch value 0–127 on every pad; release/reset; every legal velocity also traverses the production PushControllerSetup NOTE binding and is checked as the normalized callback value | Exhaustive protocol values + production-bound velocity range |
| Main and small encoders | CC 71–79 and 14–15, relative two's-complement values | All 11 controls; all signed deltas −63…+63; zero delta emits no message | Exhaustive protocol values |
| Encoder callback bounds | Eight per-mode touch-state slots | Production Browser mode rejects negative and index-8 touch/value callbacks without changing valid touched state | Boundary regression through mode callbacks |
| Encoder touch lifecycle | Mode activation/deactivation and eight touch-state slots | A touch held during Browser deactivation is cleared; another encoder can be touched after re-entry without waiting for a lost release | Production mode-transition regression |
| Encoder touch | Note On velocity 127/0 | All 9 main and 2 small touch identities | Exhaustive identities |
| Ribbon | Touch note 12 and 14-bit pitch bend | Touch/release plus every value 0…16383 and exact LSB/MSB split | Exhaustive 14-bit values |
| Push buttons and footswitches | Momentary CC press 127/release 0 | Every declared Push 1 button CC; Shift chords; Footswitch 2 CC69 mapped to its default Sustain Pedal action (CC64 press/release); Footswitch 1 CC64 kept distinct and unbound in this extension setup | Exhaustive declared map + footswitch integration |
| Button timing | Virtual monotonic clock and production button bindings | Short press released at 299 ms never becomes LONG; a held button enters LONG exactly at 300 ms; release clears the held state. The 300 ms threshold is copied from the pinned DrivenByMoss 19.2.2 AbstractHwButton contract, not guessed from Push firmware | Exact framework timing boundary |
| Pad and lower-row RGB feedback | Push RGB SysEx plus MIDI palette output | All 72 RGB SysEx addresses (64 pads + 8 lower-row controls), nibble decoding and invalid address rejection; production pad Note On output retains channel identity, base palette values and separate blink-channel overlays | Exhaustive addresses + production output wiring |
| LCD | Four independent 77-byte row SysEx frames | All 4 rows × 68 columns; all 128 seven-bit character values; four 17-character modules; 9/8 logical cells; custom glyph preservation | Exhaustive logical character space |
| Malformed protocol input | MIDI and SysEx validation | Invalid ranges, invalid row/address, malformed frames and invalid pad state transitions | Boundary cases |
| Extension output adapter | API 17 MIDI input/output doubles | CC/note/aftertouch/pitch-bend/SysEx routing, channels 0 and 15, String and byte-array SysEx | Adapter contract |
| Production controller wiring | Real assembled PushControllerSetup and production bindings | Startup, registered view/mode binding matrix, transport, Shift+Record, Note/Session/Track/Clip/Device modes, Device arrows, Session arrows and page buttons, In/Out navigation, sequencer auto-follow across pages, manual page lock and follow restoration, pad/encoder/touch/ribbon/footswitch input, LED/LCD feedback; pad output is compared with all 64 active-view LightInfo states and button LED output is checked for channel and context color | Integration scenarios + active-view output comparison |
| Transport | Stateful API-17 ITransport model | Play/stop, record, launcher overdub, metronome on/off, Shift+Metronome tick toggle and Select+Repeat Fill Mode on/off through the production trigger command | Stateful integration scenarios |
| Note Repeat and Fill | Optional API-17 INoteRepeat service that can appear after controller startup, plus stateful ITransport Fill Mode | Late service binding; main Repeat activation/deactivation; period and gate-length setting propagation; latch, pressure-to-velocity, free-running and shuffle toggles; Select+Repeat Fill Mode on/off without changing Note Repeat active state | Production mode and trigger integration; note retrigger timing and real host scheduling remain external 
| Mixer, Master and clip parameters | Eight virtual tracks, a stateful API-17 master track/project, and a note clip | Track volume/pan/send-1 on all eight encoders; ClipMode play range, loop start/length, loop/shuffle, accent, Shift fine adjustment, Delete+touch accent reset, note-clip pin and color view; DOUBLE duplicates clip content; QUANTIZE applies the configured amount; Master command and MasterMode master volume/pan/cue volume/cue mix; cue capability guard; touch and Delete+touch reset; engine toggle; previous/next project; master mute/solo, Record+ROW1 arm and ROW2 Load/Save | Production MIDI-to-mode integration with stateful IParameter, INoteClip, IMasterTrack, IProject and IApplication collaborators |
| Session clips and scenes | Eight tracks × eight clip slots plus 64 scene states | Session pad launches the correctly mapped slot; Duplicate+pad copies source to target; Delete+pad removes a clip; Stop+pad stops its track; Shift+Stop stops all clips; Scene Play pad launches and selects a scene | Stateful view integration |
| Composed Session performance workflow | Same stateful transport, eight-track mixer, Session slot model, production Push MIDI bindings and LCD feedback | Launch a Session clip from the physical bottom-left pad; start transport; switch to Volume mode and move encoder 1; return to Session and verify a complete 68-cell LCD row; Stop+pad stops only the launched track; Play stops transport; restore Track mode | Named end-to-end production-binding scenario; asserts host/model state and LCD refresh |
| Browser semantics | Stateful API-17 IBrowser/filter/result model with eight filter columns | Both row-button directions across all seven visible filter columns, first/last filter and result boundaries, all seven signed relative filter encoders, encoder touch/untouch, Delete+touch filter reset, Shift-modified encoder movement, Shift+Left/Right content-type paging, Push 1 IN/OUT horizontal seven-column viewport movement and left/right clamps without changing content type, independent empty/short/long per-column item banks, row-button bounds on a short bank and safe empty-bank row handling plus short/empty text and graphic filter rendering, result navigation, LCD marker composition and filter LED availability; all eight static ROW2 selector colors and color identifiers are checked against blink/RGB commands | Stateful integration + physical CC 62/63 production-binding scenarios + static-row safety invariant |
| Browser stale-selection progress | Filter-column selection can fail to advance during host refresh | IN and OUT terminate within the filter-column count and return immediately on no progress; neither can spin indefinitely | Timed production-command regression in both directions |
| New clip workflow and Fixed Length | Stateful cursor-track/slot-bank model plus production FixedMode / TemporaryNewCommand | New command: free-slot search, wrap-around search, stop only the cursor track after a slot is found, preserve other-track playback, Shift+New overdub disabled, no-slot and missing-track fallbacks. Fixed Length: ROW1 creates temporary durations 1/2/4/8/16/32/64/128 beats in 4/4; ROW2 selects all eight persistent defaults; ROW1 does not overwrite the persistent setting | Stateful production-path integration scenarios for both physical button rows |
| Device, track, scene and parameter navigation | Stateful API-17 bank models | First/last device boundaries, In/Out device paging, scene scroll boundaries, Session track-page boundaries, parameter-page boundaries; Device action-row state transitions for enabled/bypass, parameter-section visibility, expanded state, pinning and plug-in window open/close are each toggled twice through physical MIDI bindings and asserted against shared API-17 state; Device actions on all eight RGB-row positions, static-only device/page selectors, Device Chains activation/selection, all nine slot-chain counts (0–8), inherited action-menu LED preservation, empty-slot guards and unsupported capability guards | Stateful production-binding integration + API-state transition assertions + LED palette invariant |
| Device Layer empty slots | API-17 layer-bank collaborator can return a null item for an empty slot | Activating Device Layer mode and pressing a second-row mute/solo selector against a null layer item must be a safe no-op; production patch checks both null and `doesExist()` before toggling | Explicit production regression for the generated null-layer failure |
| Poly Sequencer | Stateful API-17 INoteClip model and production Push 1 view | Persistent scale-mapped 32-note selection; additive multi-note step programming; long-press step inspection; individual note removal; duplicate/mute/repeat compatibility; track-colored Scale fundamental; single-note duration editing and preserved whole-step duration gesture; clip notes survive Scale changes | Stateful production-view integration scenarios |
| Empty-clip sequencer playhead access | API-17 note-clip collaborator can represent an empty slot while remaining a valid adapter | The production Classic Sequencer view is rendered with an empty clip and its page-gesture path is invoked through the real view; read counters assert that the base renderer performs its single framework read while the PUSHdriver overlay and page gesture add no extra playhead reads | Runtime production-view regression; does not claim that Bitwig's internal adapter throws on such reads |
| Drum and sequencer views | Stateful API-17 INoteClip and IDrumDevice/IDrumPadBank model | Sequencer clip-page boundaries and resolution changes; D-major and G-minor-pentatonic mapping; octave-up and chromatic mapping; playhead LED movement on page one and beyond; manual page lock and live-follow restoration; long-press note-duration gesture on a non-first physical row with 128-step clips; Drum sequencer-row insertion; Drum 4 production-path clip writes across both 4-lane halves with explicit step/note assertions; Drum 8 production-path clip writes across all eight lanes with explicit step/note assertions; Drum64 4×4-block mapping for all 64 pad notes and grid rendering | Stateful view integration scenarios + physical-grid index regression 
| Raindrops input and clip writes | Production Push 1 RaindropsView over the pinned DrivenByMoss view, with a note-capable API-17 virtual track and clip | Reject MIDI notes outside the physical Push 1 range 36–99 and velocities outside 1–127 before clip mutation; verify a valid pad note clears only its mapped row and writes the mapped note sequence to the clip | Focused production-view regression; live Bitwig clip timing/resolution/playback still requires external qualification |
| Swing desktop simulator | Same VirtualPush1Device and VirtualPush1MidiBench used by the runtime suite | Headless CI constructs the complete Swing component tree, refreshes it and paints it to an in-memory image; interactive UI exposes pads, pressure, velocity, encoders, ribbon, buttons and both footswitches | UI construction/paint smoke test |
| Cross-view display and pad dispatch | Every view included in the Push 1-only assembled package | Runtime suite selects each packaged view, flushes all four 68-character LCD rows, sends all 64 pad LED states through the production output adapter and compares the physical-channel palette values, drives all 64 physical pad addresses through press/pressure/release, then runs nine deterministic modifier combinations (Shift, Select, Duplicate, Mute and five pairs) with pad pressure and release; verifies no pad or modifier remains held | Full packaged-view × pad-address matrix + active-view pad LED matrix + pairwise modifier matrix |
| Generated interaction state-machine | Seeded SplitMix64 scenario generator on the production PushControllerSetup and virtual MIDI path | Default: 16 rotating deterministic seeds plus every unique seed in the checked-in regression corpus (duplicates are removed); 256 mixed actions per packaged view/seed across pads, pressure, modifier chords, main/small encoders, encoder touch, ribbon, arrows, In/Out, row selectors, mode buttons, transport, timed long presses and host-driven track changes. Track changes are deliberately interleaved with pending view/command callbacks to exercise track observers and preferred-view hand-off across the packaged view matrix. After each scenario checks held-input cleanup, complete LCD rows and absence of Bitwig-host errors; failures report seed, view and recent action trace. The current corpus seed duplicates the first rotating seed. | 256 generated view/seed scenarios; 65,536 mixed actions per run (16 packaged views × 16 unique seeds × 256 actions) |
| Cross-mode display refresh | Every mode actually registered by PushControllerSetup | Runtime suite discovers registered mode IDs from the live ModeManager, activates each, flushes production display output and checks all four complete LCD rows | Full registered-mode display smoke matrix |
| Firmware identity parser | Extended 35-byte universal MIDI identity response | Ableton three-byte manufacturer ID, separate family/member fields and four software-revision digits; rejects foreign manufacturers, malformed digits and unsupported lengths | Dedicated parser regression test |
| LCD text and value formatting | Push 1 68-cell LCD text and 8-cell value-bar helpers | Fixed-width fitting, Unicode replacement by code point, truncation, 17-cell right-block overlays, bounded modulation markers, pan symmetry and integer extremes | Dedicated formatter regression tests |
| Packaged extension | Built JAR | Push 1-only entry point, API 17, Java 17 bytecode, required classes/resources, forbidden Push 2/foreign code, dependency resolution | Package gate |
| Build reproducibility | Generated source assembly | Repeated assembly hash comparison | Deterministic assembly |

The virtual button model mirrors Bitwig's hardware-button contract: a consumed long-press suppresses the later release command, and the virtual note-clip model persists the duration supplied to the three-argument setStep overload. These semantics are required for meaningful duration and modifier regression tests.

The runtime button proxy now also follows the pinned DrivenByMoss `AbstractHwButton` timing: it schedules a 300 ms long-press state transition. The test uses an independent monotonic virtual clock and deliberately does not run the framework's `TimeoutOptimizer` wall-clock calibration tasks, so CI timing is deterministic.

The cross-view matrix intentionally follows the assembled Push 1 package, not every view in the upstream multi-controller source tree. The upstream Raindrops view is retained and registered in the Push 1 Note menu, with a PUSHdriver override that validates physical pad notes and velocities before delegating valid events; `scripts/verify_push1.py` explicitly requires its class and registration in the packaged extension. Only unrelated controller implementations and Push 2 display/HID code are excluded. The setup's built-in command matrix separately traverses every registered view/mode pair and executes bound button, continuous and pitch-bend commands.

The exhaustive protocol checks are part of VirtualPush1RuntimeTest, the single entry point called by scripts/test_push1_extension.py in CI. It invokes the device, display-layout, protocol-exhaustive, firmware-identity, display-value-formatter, display-text and MIDI-bench checks before booting the production controller setup. Browser, mixer/Master, ClipMode, Session, Scene Play, New Clip, navigation, Drum and Sequencer scenarios use stateful API-17 collaborators and production Push 1 MIDI bindings.

## Run the bench locally

From the repository root, install a JDK 17, Python 3 and Apache Maven, then run:

```bash
python3 scripts/run_virtual_push1.py
```

To open the interactive Swing Push 1 after the automated tests pass:

```bash
python3 scripts/run_virtual_push1.py --gui
```

On Windows, use `py -3 scripts/run_virtual_push1.py` (add `--gui` for the interactive window). The runner assembles the pinned source, builds the extension, verifies the package and executes the automated virtual bench.

## What the fidelity claims mean

The bench exhaustively checks the declared digital protocol value spaces for pads, poly-aftertouch, relative encoders, ribbon pitch bend, RGB addresses and LCD character coordinates. Its production-controller tests cover the explicitly listed workflows above.

That is not the same as a measured claim that the complete physical Push 1 is simulated to 90%. No defensible 90% score exists until the project defines a complete, weighted inventory of hardware, firmware, DAW and timing behaviors. The bench currently models selected Bitwig API 17 interactions; it is not a full Bitwig runtime or a physical-device emulator.


## Recommended live Bitwig 4.3.10 qualification

These checks complement CI; they must not be reported as passed by the virtual API-17 host alone.

| Live scenario | Procedure | Evidence to record |
|---|---|---|
| Session launch timing | In a real project with several tracks and scenes, launch clips and scenes from Push 1 at the project's launch quantization | Correct target, quantized start, no unintended neighboring launch |
| Recording a musical take | Arm an instrument track, create/choose a launcher clip, record pad performance, stop and replay | MIDI note positions, note lengths, velocities and playback in Bitwig |
| Mode hand-off during playback | Keep a clip playing while switching Session, Track, Volume and Device views | Playback continues; selected track/device and controller feedback remain coherent |
| Mixer while clips play | Change volume, pan and send with the encoders while multiple tracks play | Bitwig parameter values match intended controls; no wrong-track writes |
| USB reconnect | Disconnect and reconnect Push 1 while Bitwig remains open | MIDI ports recover, controls reinitialize, no stuck notes/buttons or stale LED/LCD state |
| Physical response | Test pad velocity/pressure, ribbon, encoder feel, LCD readability and LED colors on the actual unit | Hardware/OS, firmware, observations and any repeatable anomaly |

For a useful recording test, keep the project file and the captured MIDI clip as evidence. Do not infer note-recording correctness from a simulated transport flag: the current virtual host does not implement Bitwig's real clip recording engine.

## Remaining boundaries (not software regressions)

| Area | What the bench proves | What still requires a richer host or physical test |
|---|---|---|
| Live Bitwig Studio 4.3.10 | Controller startup and tested commands against deterministic Bitwig Extension API 17 proxies | The actual Bitwig 4.3.10 process, scheduler, project state, device graph, real-time transport, device parameter values and every empty/unavailable host-bank behavior are not launched by CI |
| Real clip/scene playback | Production Session and Scene Play views launch/select virtual slots and scenes; clip duplication, deletion and stop chords are exercised | Actual arranger/launcher scheduling, clip launch quantization, latency, scene transition timing and interactions with real plug-ins remain Bitwig-host integration tests |
| Physical Push 1 | All tested software-visible MIDI addresses and Push 1 LCD/RGB protocol behavior are emulated; footswitch CC actions are exercised | USB-MIDI discovery, electrical timing, footswitch contact bounce, analog pressure/velocity response curves, firmware quirks, LED brightness and LCD glass appearance require hardware |
| Operating-system MIDI | The virtual endpoint routes MIDI callbacks without a native device | Driver installation, device enumeration, hot-plug, USB disconnect/reconnect and OS-specific MIDI behavior are not simulated |

The virtual endpoint deliberately has no OS-level USB-MIDI device, native MIDI driver, physical switch circuit, analog pressure sensor, electrical/USB timing model or Push firmware process. CI proves the tested protocol and API boundary, not undocumented Bitwig scheduler behavior or physical calibration.

Ordinary feature work should be validated by this virtual bench and its CI regression gate. Physical hardware should be reserved for qualification of the explicitly listed physical-only boundaries, not used as the routine development test loop.

## Merge protection requirement

The workflow's final check is named `quality-gate` and runs on pushes to `custom` and pull requests targeting it. The active repository ruleset `protection` (ID `27227660`) applies to the default branch and its retrieved configuration confirms that pull requests are required, `quality-gate` is a strict required status check, branch deletion and non-fast-forward updates are blocked, and no bypass actors are configured (`current_user_can_bypass: never`). The detailed branch-protection endpoint itself returns HTTP 403 to the connected integration; the readable ruleset endpoint is the evidence for the enforcement facts above. The ruleset does not require an approving review (`required_approving_review_count: 0`).


## Feature-to-test traceability

[FEATURE-TRACEABILITY.md](FEATURE-TRACEABILITY.md) maps every user-facing manual section to the production-path CI evidence and states the exact partial/conditional Device and Device Chains capabilities. Keep this crosswalk synchronized whenever the manual, API capability audit or virtual coverage changes.

## Chords 2 coverage note

Chords 2 is now included in the 15-view production runtime matrix and every deterministic fuzz seed. The runtime compares all eight physical chord rows against the upstream Chords view: each root follows the MIDI-safe octave-up rule, and the emitted scale-derived chord-extension MIDI messages remain unchanged. It also sends out-of-range note callbacks directly to Chords 2 and verifies that no chord MIDI is emitted and no inherited row-index failure occurs. The test is a controller-side API-17 proxy check; live Bitwig 4.3.10 instrument routing and a physical Push 1 audition remain external qualification items.
