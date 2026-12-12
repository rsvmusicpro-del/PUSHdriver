# Push 1 live-host and hardware qualification checklist

## Purpose

This checklist closes the evidence gap between PUSHdriver's deterministic virtual MIDI/API-17 tests and actual operation with Bitwig Studio 4.3.10 and an original Ableton Push 1. It is intentionally a manual acceptance gate: CI cannot prove USB-MIDI discovery, Bitwig's scheduler, physical pad sensors, firmware behavior or LCD readability.

Do not mark a workflow as hardware-qualified from a successful compile, virtual test or package audit alone.

## Test setup record

Record before testing:

- Bitwig Studio version: **4.3.10**
- Controller: **original Ableton Push 1** (record hardware revision if known)
- Push firmware version:
- Operating system and version:
- MIDI input/output port names:
- PUSHdriver package version and SHA-256:
- Project file and audio/MIDI device used:
- Test date and tester:

## Acceptance matrix

| Workflow | Procedure | Pass criteria | Evidence to record |
|---|---|---|---|
| Startup / MIDI | Install the built `.bwextension`, connect Push 1, select its input/output ports, restart Bitwig and reconnect once | One PUSHdriver instance loads; no duplicate DrivenByMoss Push surface; pads, buttons, LEDs and LCD initialize; disconnect/reconnect does not leave stale ports | Bitwig controller log, selected port names, startup and reconnect observations |
| Accent velocity | In a note track, test Accent short press, long press/release, pad playing, step entry and Note Repeat; compare fixed-velocity state and configured Accent encoder values | Short press toggles fixed accent; long press enters/exits Accent mode; velocity changes are audible and match the configured state; releasing restores the prior mode | MIDI note velocity capture for pad play, step entry and repeat; mode and encoder observations |
| Groove | Use a looped note clip with a clear metronomic pattern; change Shuffle Amount, Shuffle Rate, Accent Amount, Accent Phase and Accent Rate; enable/disable Groove and reset a parameter with Delete+encoder touch | Each exposed parameter changes the intended Bitwig groove property; reset returns the documented default; timing and accent changes are audible, reversible and do not alter unrelated clip data | Before/after parameter values, audio/MIDI capture, exact loop and tempo |
| Note Repeat / Fill | Hold pads while changing repeat period, gate length, latch, pressure velocity, free-running and shuffle; test Select+Repeat Fill separately | Repeated notes have the selected rate and gate; latch and pressure behave consistently; Fill changes transport fill behavior without toggling Note Repeat; release/stop leaves no stuck notes | MIDI event timestamps, note-on/off pairs, controller log and repeat settings |
| Record Quantize | Record a known off-grid pattern with supported record-quantize settings; compare disabled and enabled cases, grids and note lengths | Bitwig applies only the selected supported quantization; unsupported settings provide clear feedback and do not silently alter unrelated note data | Original and recorded MIDI event positions, selected grid/length, project copy |
| Automation | Record automation in arranger and clip launcher; toggle write modes and reset overrides; stop/restart playback and switch tracks | Automation writes to the intended lane and mode; reset clears overrides only where supported; delayed callbacks do not write to a stale track or after controller deactivation | Automation lane screenshots, event values, track-switch and stop/restart observations |
| Sequencer overlays / lifecycle | Enter/exit Classic and Poly Sequencer repeatedly, switch tracks and views while playback runs, then return to the sequencer | Correct view owns pad/encoder input and display; no stale note updates, duplicated edits, stuck LEDs or callbacks targeting an inactive view | Reproduction sequence, MIDI log and Bitwig log |
| Arrangement note editing | Select a MIDI clip on Bitwig Arranger, enter Push 1 Shift+CLIP, add/change/delete notes in Sequencer, Poly Sequencer, Drum, Drum 4, Drum 8 and Raindrops, select another Arranger clip, then return with Shift+CLIP | Only the selected Arranger clip is modified; the cursor follows the newly selected clip; empty selection is refused; returning to Launcher edits the Session cursor again | Before/after MIDI clips, screenshots of selected Arranger clip, MIDI event capture and controller log |
| Drum 4 / Drum 8 / Drum64 | Test every lane and step coordinate; browse Drum64 bank pages through both limits; inspect LCD range and pad colors for selected, playing, muted and empty pads | Drum4/8 lane-step mapping matches the documented matrix; Drum64 bank advances by 16 pads; LCD range exactly matches the audible/mapped MIDI notes; LED states match the selected device | Pad-to-note table, LCD photos, MIDI capture, mute/solo/selected state screenshots |
| Display / physical controls | Test all four LCD rows, glyphs, encoder touch, ribbon endpoints, pad velocity/pressure and footswitch inputs if connected | Display remains legible and correctly aligned; physical controls report stable values without missed or duplicated input | Photos/video plus observed control ranges and firmware details |

## Result handling

For each row, record **Pass**, **Fail**, **Blocked** or **Not applicable**. A failure must include the exact steps, project copy, expected result, actual result and relevant log/MIDI capture. Do not silently downgrade a failure to a documentation limitation.

A release may be called **virtual-CI validated** when the repository quality gate passes. It may be called **live-host qualified** only after all applicable Bitwig procedures pass. It may be called **Push 1 hardware qualified** only after the physical control, display and MIDI procedures pass on the target controller.

## Current status

No live Bitwig 4.3.10 process or physical Push 1 is available to this repository automation. Therefore every procedure above remains **Not run** until a tester records results. In particular, Groove timing, Note Repeat scheduling, Record Quantize, Accent velocity and automation-envelope recording must not be described as hardware-qualified before that evidence exists.
