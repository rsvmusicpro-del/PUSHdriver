# Source ownership and single-implementation policy

## Authority

The hash-verified DrivenByMoss 19.2.2 snapshot in `vendor/DrivenByMoss/` is the sole owner of upstream Push controller modes. PUSHdriver must never add or overlay project-owned `DeviceParamsMode`, `DeviceChainsMode`, or `DeviceBrowserMode` classes. Device, Chains and Browser state transitions and row semantics remain in the upstream classes.

PUSHdriver may adapt upstream behavior only through narrowly scoped, reviewed patches where Bitwig/Push 1 integration requires them. Every such patch must be listed in `PATCH_TARGET_ALLOWLIST` in `scripts/check_source_ownership.py`. A second mode implementation is prohibited, not merely allowlisted. The shared `AbstractMode` touch-state accessors reject negative and out-of-range encoder indices, and deactivation clears transient touch flags so a swallowed encoder-release event cannot lock another mode on re-entry. The DeviceParamsMode-specific In/Out methods and DeviceBrowserMode filter-column navigation methods were removed. The Push 1 In/Out command adapter now calls the upstream mode's existing item/page methods; it owns no Device or Browser state machine.

## Required review for ownership changes

Before adding or changing an override or assembly patch, review the upstream implementation and callers, the physical Push 1 MIDI/LED contract, other modes/views sharing those controls or pads, settings registration, and the production-path virtual test. Update the exact inventory in the same change and explain the reason in the pull request.

## What CI rejects

- New or removed project overrides not reflected in the reviewed exact allowlist.
- Any project-owned mode class, including Device/Chains/Browser.
- Any new upstream patch target not reflected in the exact patch allowlist.
- Shadow files whose package-qualified type identity differs from the upstream class they replace.
- Duplicate public fully-qualified Java types in the assembled source tree.
- An assembled Device class inventory that differs from pinned upstream.
- Reintroduction of the PUSHdriver-specific DeviceParamsMode navigation methods.

This is a source-ownership gate, not a claim that static analysis can prove every runtime MIDI mapping conflict. The production virtual bench remains mandatory; live Bitwig and physical Push 1 qualification remain separate.

## Root cause

The old guard only searched for three named files under `overrides/java/.../mode/device`. The assembly script can also mutate upstream classes directly with `replace_once`, and it overlays all files in `overrides/java`. Neither path had a complete, reviewed ownership inventory. The virtual tests were behavior-oriented: if their expected row roles mirrored the implementation, the simulator could confirm the same incorrect contract. The new gate independently checks ownership and patch-surface drift before runtime tests.


## In/Out adapter boundary

The Push 1 In/Out command classes may choose which existing upstream item/page method to call, based on the upstream mode's own state. They must not own filter-column cursors, duplicate navigation state, or add new methods to Device/Browser mode classes. The virtual runtime test asserts device selection, parameter-bank scrolling and Browser content-type paging through those upstream methods.


## Current intentional project-owned classes

These are explicit, reviewed overlays or additions, not parallel classes loaded alongside an upstream class:

| File | Ownership role |
|---|---|
| `PageLeftCommand`, `PageRightCommand` | Push 1 In/Out command adapter. They call existing upstream mode item/page methods; they do not maintain Device or Browser state. |
| `PushCursorCommand` | Shift-aware arrow routing through the active mode's existing navigation API and the scene bank. |
| `SequencerView`, `PolySequencerView` | Push 1-specific sequencer presentation and note/step editing built on DrivenByMoss abstract sequencer views. The Poly overlay adds persistent chord selection, additive insertion, chord inspection, per-note removal and merge-copy while preserving inherited timing/repeat/mute behavior. They replace the upstream concrete view classes at the same FQCN; the vendor sources remain untouched. |
| `PushNewCommand` | New Push 1 clip-launcher command extending the upstream New command; not a second mode. |
| `Push1DisplayGlyphs`, `Push1DisplayLayout`, `Push1DisplayProtocol`, `Push1DisplayText`, `Push1DisplayValueFormatter`, `Push1FirmwareVersion` | New Push 1 LCD/protocol support types; no upstream class is shadowed. |
| `Push1SignalProcessing` | Opt-in MIDI-domain DSP, per-note pressure filters, encoder acceleration, note lifecycle, MIDI validation and separate visual/critical queues. Defaults are identity/bypass; called by the Push 1 production surface. |
| `PushConfiguration` | Explicit upstream overlay: exposes opt-in Push 1 second-stage velocity, pressure threshold/curve, One Euro smoothing and encoder-acceleration preferences; defaults preserve the hardware-only response. |
| `PushControllerSetup` | Explicit upstream overlay: wraps the Push 1 MIDI output with the visual-diff adapter; Push 2 keeps the unwrapped output. |
| `PushControlSurface` | Explicit upstream overlay: connects opt-in velocity/pressure/encoder processing to the live Push 1 MIDI callback and resets state on shutdown; Push 2 path remains unchanged. |
| `Push1VisualDiffMidiOutput` | Output decorator used only by Push 1: suppresses unchanged pad LED states and LCD rows; all musical messages and non-display SysEx pass through. |

The two sequencer views are the largest remaining full-class overlays. They are not simultaneously registered beside another class with the same FQCN, but they can drift from future upstream changes. Their exact allowlist entry and the production runtime bench are mandatory until they can be reduced to smaller extension points.


## Physical In/Out direction contract

In is CC62 on the left/Page Left button and advances to the next device, parameter page or Browser content type. Out is CC63 on the right/Page Right button and moves to the previous item/page. The command adapters must delegate to the upstream methods in those directions. The static ownership gate and virtual runtime bench both enforce this mapping so a swapped label, command or test constant cannot pass unnoticed.

The Push 1 color menu is an intentional upstream adaptation: `DAWColor.java` is regenerated during assembly with 64 RGB values from the pinned Push 1 hardware palette, while `PushColorManager.java` maps each enum ordinal to the same static pad palette index. The exact source patch is allowlisted in `scripts/check_source_ownership.py` and validated after assembly by `scripts/check_push1_color_palette.py`.

Push 1 LCD label fitting is also an intentional upstream adaptation: `AbstractTrackMode` and `NoteMode` are patched only to defer early name shortening to the shared physical-cell fitter. The patch preserves existing ASCII transliteration and includes selection markers before truncation. The exact source patch targets are allowlisted and checked in CI.

Push 1 Accent mode is adapted in place rather than shadowed: only the eighth encoder owns the displayed fixed-velocity parameter, and the value is bounded to MIDI velocity 1–127. The source patch is explicitly allowlisted and its empty-encoder, direction and saturation behavior is exercised through the production virtual MIDI bindings. QuantizeMode keeps Record Quantize on the physical lower row, and its optional note-length and amount controls are capability-gated both at display/LED and input boundaries.


## Chords 2

- `Chords2View` is a narrowly scoped Push 1 view adaptation that extends the existing upstream `ChordsView`; it is not a second chord engine or a replacement for `AbstractChordView`.
- The view reuses upstream chord qualities, active-scale chord-tone calculation, scene buttons, accent and velocity behavior.
- Its only note-layout change is a MIDI-safe octave displacement of the mapped root. The delete gesture deliberately uses the unshifted scale map so editing still clears the original note row.
- `Views.CHORDS_2` is appended to the enum to preserve existing enum ordinals, registered by `PushControllerSetup`, and placed in the final available Note-view selector slot.


The Push 1 Ribbon context menu is another narrowly scoped upstream adaptation: `RibbonMode` is patched in place so the physical upper/lower button rows select the matching upper/lower LCD choices. Its Push 1-only LED feedback uses the existing static orange/red palette on ROW1 and the existing RGB green/white palette on ROW2. Push 2 retains the upstream behavior. `RibbonMode.java` is explicitly listed in the patch target allowlist and covered by the menu-row regression guard.
