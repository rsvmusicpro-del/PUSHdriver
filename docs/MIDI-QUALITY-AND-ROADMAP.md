# MIDI quality strategy and compatibility boundary

## Target contract

PUSHdriver targets the original Ableton Push 1 over the Bitwig Studio 4.3.10 controller API 17. The Push 1 hardware protocol is MIDI 1.0 plus Ableton's documented manufacturer SysEx. The extension must therefore optimize and validate MIDI 1.0 at the Bitwig API boundary; it must not emit MIDI 2.0 UMP packets or claim MIDI 2.0 precision the hardware and host path do not expose.

MIDI 2.0 is an extension of MIDI 1.0, not a replacement. Its expanded channel-voice resolution and additional data formats require compatible transport, host, and device capability negotiation (MIDI-CI). The Push 1/API-17 path has not established a MIDI 2.0 transport contract. MIDI 2.0 concepts are useful design references, but silently inserting them into this MIDI 1.0 controller extension would break compatibility.

References:
- MIDI Association, MIDI 1.0 Detailed Specification: https://midi.org/midi-1-0-detailed-specification
- MIDI Association, MIDI Specifications and MIDI 2.0 compatibility: https://midi.org/specs
- MIDI Association, MIDI-CI: https://midi.org/midi-ci-specification
- MIDI Association, UMP and MIDI 2.0 Protocol: https://midi.org/universal-midi-packet-ump-and-midi-2-protocol-specification
- Ableton, Push 1/2 Aftertouch behavior: https://help.ableton.com/hc/en-us/articles/209072349-Push-1-2-Aftertouch

## Implemented output safeguards

1. Channel-voice status and data bytes are checked at the final Bitwig MIDI output adapter. Invalid values are rejected rather than masked.
2. SysEx frames are checked for F0/F7 framing and seven-bit payload bytes in both binary and hexadecimal-string paths. Binary payloads are copied before host hand-off.
3. Channel arguments are validated before adding them to status bytes. This prevents channel 16 from carrying into the next status family (for example, Note On 0x90 + 16 becoming Polyphonic Aftertouch 0xA0).
4. Program changes validate channel, bank MSB/LSB and program number before sending either bank-select CC, preventing partial output when an argument is invalid.
5. Tests cover all 1,835,008 valid three-byte channel-voice combinations, every invalid 8-bit status, out-of-range data-byte values, and both boundary channels (0 and 15). Binary and hexadecimal SysEx payload validation exhausts every byte value: 0–127 accepted, 128–255 rejected.

## Push 1 performance-mode pressure routing

The Push 1 input subscription includes polyphonic key pressure (MIDI status 0xA0). The aftertouch command is registered for all eight live pad-playing layouts: Play, Chords, Chords 2, Piano, Drum, Drum4, Drum8 and Drum64. Chords and Chords 2 use scale-mapped notes; Drum4 and Drum8 are separate view instances. Registering only the standard Play, Piano, Drum and Drum64 views would leave these additional performance layouts without view-level pressure conversion/forwarding.

Clip-editing layouts (Classic Sequencer, Poly Sequencer and Raindrops) are deliberately excluded: their pads edit note events rather than auditioning live instrument notes. Existing conversion settings remain authoritative: filter, mapped polyphonic aftertouch, channel aftertouch, or configured CC. Invalid/unmapped pad notes are not forwarded in polyphonic mode.

Virtual source-contract tests verify the input subscription, six-view registration, and the conversion paths. They do not measure pressure curves, pad calibration, event latency, or the behavior of a physical Push 1 in Bitwig 4.3.10.

## Mix and edit controls: repeated-motion semantics

The Push 1's rotary encoders use signed 7-bit two's-complement relative deltas: 0 is no movement, 1..63 are positive increments, and 64..127 are negative increments (-64..-1). The Push setup now uses a dedicated `Push1RelativeValueChanger`, which enforces the host value range and signed output range; raw 7-bit MIDI bytes are checked at the MIDI ingress boundary, while Bitwig's framework may pass normalized 10-bit values to direction checks. It also rounds relative movement symmetrically before clamping: the generic base implementation truncated floating-point parameter values toward zero, causing positive and negative turns to produce different step sizes at fractional sensitivities. The exhaustive regression test verifies all 128 values, encode/decode round-trips, malformed-byte rejection, zero-delta no-op, repeated identical ticks, symmetric positive/negative movement, acceleration magnitude and parameter-bound saturation.

**Do not deduplicate relative encoder packets by equal bytes or short time windows.** Two consecutive CC messages with the same controller and value (for example, two successive +1 ticks) are two deliberate detents. Suppressing them would lose user movement. A value of zero is a genuine no-op. Larger magnitudes are deliberate acceleration and must not be reduced to a one-step change.

Control types must be treated separately:

- Relative encoders (volume, pan, sends, device parameters, browser navigation and edit controls): decode each valid delta exactly once and accumulate it against the current DAW value. Clamp at the parameter's legal range; never wrap.
- Absolute controls (fader-like values): the value describes a target position, not a delta. Repeated identical positions are idempotent state assignments, but must not be globally suppressed before touch/automation handling.
- Momentary buttons and touch sensors: pair DOWN/UP edges; do not convert a held control into repeated toggles. A legitimate press after a release remains a new action.
- Musical pads and note-repeat: repeated note events are musical data, not duplicates. Never debounce or coalesce Note On/Off, pressure or ordered note events.
- Feedback (LED/LCD): redundant state frames may be coalesced only after the newest state is known, while preserving required ordering and critical note/control traffic.

Ableton Live's documented Relative (lin 2's Comp.) mapping for Push User Mode matches the controller's two's-complement family. Live also supports acceleration-aware relative encoders and absolute-control takeover modes (Pick-Up / Value Scaling) for bank switching. PUSHdriver's native Bitwig integration instead uses the host API's parameter observers and relative value changer; it must not pretend to offer Live's exact MIDI-map takeover setting where Bitwig's controller API does not expose it.

The mixer and device-edit paths share the same relative value changer, so the same decoder contract applies to track volume/pan/send, device parameter pages, browser columns, loop/tempo and other encoder-driven edits. The regression test is intentionally independent of wall-clock timing: event timing is not a safe basis for deciding whether equal relative deltas are duplicates.

## Next qualification and optimization areas

These require distinct tests and must preserve MIDI data semantics:

- Note lifecycle: note-on/off pairing, velocity-zero note-off, duplicate note handling, all-notes-off recovery, and cleanup when the controller disconnects or changes mode.
- Expression: polyphonic aftertouch versus channel pressure routing, pressure threshold/curve settings, and per-pad expression fidelity.
- Encoder input: exact relative-encoding semantics, zero/no-op values, wraparound and acceleration; never suppress repeated equal relative deltas. Duplicate detection must be specific to the semantic event class.
- SysEx: Push-specific LCD/RGB command shape, payload length, manufacturer/device identity, safe startup/shutdown and response timeouts.
- Feedback traffic: diff-based LED updates, redundant message suppression, ordering of static and blink layers, and bounded bursts without dropping critical note/control events.
- Scheduling: event-loop ownership, bounded queues, coalescing only idempotent display/control feedback, and never coalescing Note On/Off or ordered SysEx.
- Recovery: disconnect/reconnect, stale callbacks, panic/All Notes Off policy and deterministic restoration of controller state.
- Real-host qualification: MIDI monitor captures, CPU/latency measurements, long-duration stress and physical Push 1 verification.

No change should introduce a background MIDI thread or a new native MIDI stack inside the Bitwig extension unless the API contract and thread-safety are documented. Bitwig owns the hardware MIDI transport here; third-party MIDI libraries such as JUCE/RtMidi are not a drop-in replacement for the host's controller-port API.

## Evidence boundary

Virtual tests prove software-level contracts and deterministic scenarios. They do not prove USB scheduling, analog pad pressure calibration, firmware timing, Bitwig's undocumented internals, or the physical LCD/LED appearance. Those remain explicit live-host and hardware qualification tasks.


## Exact musical-grid arithmetic (Push 1 math-preserving refinement)

The Push 1 melodic scale grid now uses Euclidean integer division (`floorDiv` / `floorMod`) to resolve scale degrees. This makes negative degree offsets mathematically well-defined: the octave quotient is rounded toward negative infinity and the interval-table index is always in `[0, scaleSize)`. For every scale and layout currently shipped by DrivenByMoss, the resulting 8×8 note matrix is byte-for-byte/value-for-value identical to the previous implementation; the change removes reliance on a one-octave special case for negative offsets.

Classic and Poly sequencer views calculate the existing whole-beat page-length floor with exact rational arithmetic for the eight fixed resolutions (binary and triplet). The floor contract and resolution choices are unchanged; integer numerators/denominators replace floating-point multiplication before flooring. The calculation uses 64-bit intermediates and is tested at negative sentinels, ordinary ranges and large integer bounds.

Regression coverage characterizes every existing scale/layout matrix against the pinned legacy mapping and exhaustively checks the rational page-length calculation over a broad step range. No scale, chord, pad assignment, pattern, step resolution, quantization setting, MIDI event or user-facing control has been added or changed. The vendor snapshot remains pinned; the mathematical refinements live in reviewed project overlays.
