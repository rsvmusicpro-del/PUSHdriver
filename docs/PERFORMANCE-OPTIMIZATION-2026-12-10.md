# PUSHdriver performance pass — 2026-12-10

## Scope

This pass reviews the complete project-owned override layer and the source transformations applied while assembling DrivenByMoss 19.2.2. It targets interactive MIDI handling and the recurring Push 1 LED/LCD refresh path. It does not change note timing, quantization, MIDI identities, pad geometry, scale math, or DAW ownership.

## Changes in this pass

- **Classic Sequencer selected-note feedback:** continuation lookup previously repeated the same backward clip scan once for every selected edit note. The assembled `AbstractSequencerView.isEditOrContinuation` now finds the nearest note start once, then checks whether that start is selected. This changes the clip-query work from repeated scans proportional to selected-note-count × note-duration to one scan proportional to note-duration plus a small selected-note lookup.
- **Poly Sequencer refresh:** the 64 visible step summaries each aggregate 128 MIDI pitches. The PUSHdriver override now reuses a `NotePosition` and `DefaultStepInfo` scratch pair rather than allocating two objects per visible step on every refresh. Aggregation and mute semantics remain unchanged.
- **Sequencer lifecycle hot paths:** removed redundant synchronized engine activation checks from per-frame redraw and input callbacks. View activation/deactivation remains the authoritative lifecycle boundary; engines are still activated/deactivated in the corresponding view callbacks.
- **Chords 2:** the unshifted 128-note scale matrix is snapshotted when note mapping is refreshed. Chord presses and Delete no longer request and clone the complete matrix for each event.
- **LCD text fitting:** replaced `IntStream`/lambda traversal with direct code-point loops in the recurring fixed-width text formatter and right-block overlay. Unicode replacement, tab/newline normalization and the Push firmware ellipsis code remain unchanged.
- **Parameter bars:** ordinary value bars now render directly into the final builder instead of allocating an eight-element array and joining it on each update. Modulation formatting retains the existing cell-array path because it must alter individual cells.
- **Custom glyph inspection:** pixel reads now inspect the immutable glyph table directly; the public bitmap accessor remains defensive-copying.
- **Note Repeat service discovery:** the optional default MIDI input / Note Repeat service is refreshed on mode activation and relevant input events, not during every LCD/graphic-display or LED-color refresh. The virtual bench asserts that display flushing performs no extra default-input lookups.

## Work deliberately not attempted

The Poly Sequencer still checks the 128 MIDI pitches for each of its 64 visible steps (up to 8,192 `getStep` reads per full grid draw). This is required to preserve arbitrary MIDI-note visibility with the current API-17 clip interface. Reducing that query count safely requires a reliable note-change observer/cache invalidation contract from Bitwig; a time-based cache could make newly recorded or edited notes appear late, so it was not introduced.

The display protocol still creates one encoded SysEx string per LCD row because Bitwig's `IMidiOutput.sendSysex` interface accepts the hexadecimal string form. No output coalescing or dropped-frame policy was introduced: that could make the controller feel less responsive or leave stale LEDs/LCD content.

## Verification and measurement limits

The required virtual Push 1 quality gate exercises production MIDI bindings, view transitions, LED/LCD formatting, generated action sequences, MIDI concurrency and the Java 17 extension package on Linux and Intel macOS.

The virtual host is not a physical Push 1 and does not model Bitwig's real-time scheduler, USB/MIDI driver buffering, device firmware, or the host's internal clip-query cost. Therefore this pass reports structural work/allocation reductions, not a fabricated millisecond or percentage latency improvement. The next measurement step is a repeatable live capture in Bitwig 4.3.10 with the physical Push 1, comparing pad-to-action, encoder-to-parameter, and playhead-to-LED/LCD response under a dense project.


## Additional safe LCD row-composition optimization

The assembled API framework's `AbstractTextDisplay.done(row)` previously built each row with repeated immutable string concatenation across its eight cells. PUSHdriver now assembles the same cell sequence with one pre-sized `StringBuilder`. This preserves the exact cell order, full-row override path, and Java's existing null-to-`"null"` append semantics while removing intermediate row strings. The pinned vendor snapshot remains unchanged; the assembly patch target is explicitly allowlisted. The full production virtual runtime must pass, including LCD output checks across all registered views. No physical LCD timing claim is made.
