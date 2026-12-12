# MIDI quality strategy and compatibility boundary

## Target contract

PUSHdriver targets the original Ableton Push 1 over the Bitwig Studio 4.3.10 controller API 17. The Push 1 hardware protocol is MIDI 1.0 plus Ableton's documented manufacturer SysEx. The extension must therefore optimize and validate MIDI 1.0 at the Bitwig API boundary; it must not emit MIDI 2.0 UMP packets or claim MIDI 2.0 precision the hardware and host path do not expose.

MIDI 2.0 is an extension of MIDI 1.0, not a replacement. Its expanded channel-voice resolution and per-note controls require compatible transport, host, and device capability negotiation (MIDI-CI). The Push 1/API-17 path has not established that contract. MIDI 2.0 concepts are useful design references, but silently inserting them into this MIDI 1.0 controller extension would break compatibility.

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
5. MPE zone operations are restricted to the defined lower/upper master-channel status bytes and validate member count/range values before any RPN messages are emitted.
6. Tests cover all 1,835,008 valid three-byte channel-voice combinations, every invalid 8-bit status, out-of-range data-byte values, and both boundary channels (0 and 15). Binary and hexadecimal SysEx payload validation exhausts every byte value: 0–127 accepted, 128–255 rejected.
7. MPE regression tests emit 896 valid lower/upper-zone RPN messages, examine all 256 possible zone/status values (only 0xB0 and 0xBF accepted), and reject out-of-range member counts and pitch-bend ranges without partial output.

## Push 1 performance-mode pressure routing

The Push 1 input subscription includes polyphonic key pressure (MIDI status 0xA0). The aftertouch command is now registered for all live pad-playing layouts: Play, Piano, Drum, Drum4, Drum8 and Drum64. Drum4 and Drum8 are separate view instances, so relying on the standard Drum registration left their pressure events without the view-level conversion/forwarding command.

Clip-editing layouts (Classic Sequencer, Poly Sequencer and Raindrops) are deliberately excluded: their pads edit note events rather than auditioning live instrument notes. Existing conversion settings remain authoritative: filter, mapped polyphonic aftertouch, channel aftertouch, or configured CC. Invalid/unmapped pad notes are not forwarded in polyphonic mode.

Virtual source-contract tests verify the input subscription, six-view registration, and the conversion paths. They do not measure pressure curves, pad calibration, event latency, or the behavior of a physical Push 1 in Bitwig 4.3.10.

## Next qualification and optimization areas

These require distinct tests and must preserve MIDI data semantics:

- Note lifecycle: note-on/off pairing, velocity-zero note-off, duplicate note handling, all-notes-off recovery, and cleanup when the controller disconnects or changes mode.
- Expression: polyphonic aftertouch versus channel pressure routing, pressure threshold/curve settings, and per-pad expression fidelity.
- Encoder input: exact relative-encoding semantics, zero/no-op values, wraparound, acceleration and duplicate suppression.
- SysEx: Push-specific LCD/RGB command shape, payload length, manufacturer/device identity, safe startup/shutdown and response timeouts.
- Feedback traffic: diff-based LED updates, redundant message suppression, ordering of static and blink layers, and bounded bursts without dropping critical note/control events.
- Scheduling: event-loop ownership, bounded queues, coalescing only idempotent display/control feedback, and never coalescing Note On/Off or ordered SysEx.
- Recovery: disconnect/reconnect, stale callbacks, panic/All Notes Off policy and deterministic restoration of controller state.
- Real-host qualification: MIDI monitor captures, CPU/latency measurements, long-duration stress and physical Push 1 verification.

No change should introduce a background MIDI thread or a new native MIDI stack inside the Bitwig extension unless the API contract and thread-safety are documented. Bitwig owns the hardware MIDI transport here; third-party MIDI libraries such as JUCE/RtMidi are not a drop-in replacement for the host's controller-port API.

## Evidence boundary

Virtual tests prove software-level contracts and deterministic scenarios. They do not prove USB scheduling, analog pad pressure calibration, firmware timing, Bitwig's undocumented internals, or the physical LCD/LED appearance. Those remain explicit live-host and hardware qualification tasks.
