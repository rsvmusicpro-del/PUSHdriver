# Push 1 hardware capability audit and safe DSP roadmap

Scope: original first-generation Ableton Push (2013), PUSHdriver on Bitwig Studio 4.3.10 / controller API 17. This document deliberately distinguishes the physical Push 1 from later Push generations.

## Hardware facts that matter to the extension

The original Push 1 is a USB-connected controller with no standalone computer/OS. Its original published feature set includes:

- 8x8 (64) velocity- and pressure-sensitive, multicolour/RGB pads.
- Eleven touch-sensitive endless encoders: eight parameter encoders, one master encoder and two smaller encoders.
- A four-line alphanumeric LCD (not the colour display used by Push 2).
- A touch strip with 24 indicator LEDs; it can serve pitch bend or navigation/control roles.
- Two assignable footswitch inputs.
- A USB connection and external power input.

Important generation boundary: do not attribute Push 3's XY-sensing MPE pads, standalone processor, wireless/network features or modern MIDI 2.0/UMP capabilities to Push 1. Push 1's supported expressive pad path here is MIDI 1.0 velocity plus channel pressure or polyphonic key pressure, not per-pad X/Y coordinates. MIDI 2.0, UMP, MPE X/Y and device-side Wi-Fi are not capabilities to emulate or advertise for this hardware.

The original product announcement documents the 64 velocity/pressure pads, 11 touch encoders, four-line LCD, 24 touch-strip LEDs and two footswitch inputs. Ableton's Push 1 manual documents the user settings and control behaviour. Ableton's support note documents the aftertouch threshold. Independent teardown material describes the internal board/sensor mounting and connector construction; it is useful for repair context, not a normative electronic interface specification.

## Current implementation evidence in PUSHdriver

The production setup and virtual-device suite already cover substantial hardware use:

| Physical capability | Current implementation evidence | Assessment |
|---|---|---|
| 64 pads, note on/off and 7-bit velocity | Production pad bindings; exhaustive 1..127 velocity sweep and note-off checks | Covered in virtual production path |
| Pad pressure | Startup SysEx selects polyphonic key pressure; input subscribes to 0xA0; per-view conversion registered for Play, Chords, Chords 2, Piano, Drum, Drum4, Drum8 and Drum64 | Broad coverage; physical feel still needs hardware test |
| 11 touch-sensitive encoders | Eight main, master and two small encoders are bound to touch-note events; virtual tests exercise touch/release and parameter reset | Covered; verify each physical unit over repeated sessions |
| Relative encoders | Signed 7-bit two's-complement decoder, symmetric rounding, saturation and sensitivity validation | Covered; no packet deduplication (correct for detents) |
| Touch strip | Pitch bend input, touch note, mode selection (pitch, CC, combined, fader, last touched, note-repeat use) and ribbon LED/value SysEx | Broadly covered; physical end-stop/LED calibration still needed |
| LCD | Push 1 text display and layout rendering | Implemented; verify readability and update cadence on device |
| RGB pad/button LEDs | Palette/colour feedback through Push MIDI/SysEx output | Implemented; audit every mode's state transitions and output traffic |
| Footswitches | CC64 sustain path and configurable second footswitch path are represented in production and virtual tests | Implemented; verify both physical sockets and polarity/press-release |
| Firmware settings | Pad threshold, velocity curve, LED brightness and aftertouch mode are sent using Push 1 SysEx | Implemented; avoid applying a second software curve by default |
| USB/MIDI transport | Push 1 MIDI discovery and MIDI short-message/SysEx validation | Implemented; physical port naming and reconnect still need hardware matrix |

This is an implementation audit, not a claim that every feature has been certified against a physical unit. The CI virtual Push 1 is deterministic and valuable, but cannot detect worn pads, USB connector faults, actual display contrast, LED brightness variation, footswitch polarity, or differences between OS MIDI drivers.

## Implemented production signal-processing and output improvements

The opt-in algorithms are now connected to the Push 1 production surface and exposed as Bitwig preferences in the **Push 1 Expression** category:

- **Software velocity curve:** Hardware only (default/identity), Softer, or More responsive. This is a second-stage curve and is deliberately off by default because Push firmware already applies its own velocity curve.
- **Software aftertouch threshold:** 0..126, default 0; separate from the Push firmware threshold.
- **Software aftertouch curve:** Linear (default), Softer, or More responsive.
- **Pressure smoothing:** Off (default), Balanced, or Responsive. The One Euro filter is maintained per MIDI channel/note and is reset at note-on, note-off and shutdown.
- **Encoder acceleration:** Off (default), Low, or High. Timing is tracked independently for all eleven encoders; no detents are deduplicated.
- **Input validation:** Channel-voice data bytes are range-checked before dispatch; malformed or non-7-bit SysEx payloads are rejected before device-inquiry parsing.
- **Visual state diff:** The Push 1-only output decorator suppresses repeated identical pad LED states and repeated identical LCD row frames. Pad channels 0, 10 and 14 are cached independently. Non-display SysEx, pitch bend, CC, note and other musical output are passed through immediately and are never queued behind visual work.
- **Lifecycle:** Signal-processing state and visual caches are invalidated at surface shutdown so the next startup can republish a complete hardware state.

The 14-bit pitch-bend conversion and critical-event FIFO remain independently tested primitives. The production ribbon path continues to use DrivenByMoss/Bitwig's direct pitch-bend output rather than introducing an asynchronous queue that could delay musical control events. The output decorator performs synchronous state-diff suppression, not delayed LED scheduling; this preserves the existing update order and avoids dropping intermediate critical MIDI.

## Safe mathematical improvements

The key principle is to add optional, bounded processing after raw MIDI validation and before DAW parameter dispatch. Keep the existing raw path as the default. Do not silently transform velocity/pressure twice: Push firmware already applies its selected pad velocity curve and aftertouch threshold before the extension receives the resulting MIDI values.

### 1. Velocity response (optional software profile only)

If a future mode explicitly opts into software velocity shaping, use a monotonic endpoint-preserving power curve:

\[
v_{out}=\operatorname{round}\left(1+126\left(\frac{v_{in}-1}{126}\right)^\gamma\right),
\quad v_{in}\in[1,127],\;\gamma>0
\]

- \(\gamma=1\): linear.
- \(\gamma>1\): softer response at low input values.
- \(0<\gamma<1\): more response to light hits.

Generate a 127-entry lookup table when the setting changes, clamp to [1,127], enforce monotonicity, and preserve both endpoints. Do not enable this on top of the hardware velocity curve unless the user explicitly selects a second-stage profile. Default remains identity.

### 2. Aftertouch dead-zone remapping (optional, explicit)

For an explicitly selected software threshold \(t\in[0,126]\), remap pressure as:

\[
p'=127\left(\frac{\max(0,p-t)}{127-t}\right)^\gamma
\]

with \(p\in[0,127]\), \(\gamma>0\), and final rounding/clamping to [0,127]. A threshold of 127 means disabled/zero output and must be represented explicitly to avoid division by zero. The extension must not assume this is the same as the hardware threshold: Ableton's firmware setting already scales the remaining physical pressure range to the full MIDI range. Therefore software remapping is opt-in and should normally use threshold 0 when hardware thresholding is active.

### 3. Pressure smoothing without destroying expression

If real Push units exhibit noisy pressure, evaluate an optional One Euro filter per active MIDI note (not one shared filter for all pads). It adapts the cutoff to signal speed: low movement is smoothed, fast gestures retain responsiveness. Use timestamp deltas, clamp invalid/large deltas, and reset the filter on note-on/note-off and device reconnect. Expose a zero-latency/bypass default. A simple EMA is easier but has fixed lag:

\[
y_n=\alpha x_n+(1-\alpha)y_{n-1},\quad 0<\alpha\leq1
\]

Never filter note-off, note-on, encoder detents, or button edges. Never allow a filter to keep a note alive after note-off.

### 4. Encoder precision and acceleration

Push 1 relative encoders use signed 7-bit deltas. Preserve all 128 wire values and repeated detents. For any future acceleration, derive it from elapsed time between successive nonzero detents, not from dropping/repeating MIDI packets:

\[
g(\Delta t)=\operatorname{clamp}\left(1+k\left(\frac{1}{\max(\Delta t,\epsilon)}\right)^q,g_{min},g_{max}\right)
\]

Apply the multiplier to the signed delta before symmetric rounding; clamp only at the destination parameter bounds. Because the Bitwig callback timestamp quality and physical detent cadence must be measured, acceleration must remain opt-in until hardware tests establish stable behaviour.

### 5. Output scheduling and LED/LCD efficiency

Treat LED and display updates as state replication, not as a firehose. Maintain a last-sent frame, send only changed cells/segments, coalesce superseded visual states, and keep note/transport-critical MIDI independent of the display queue. Use bounded queues and explicit reconnect invalidation (force a full refresh after reconnect). Do not drop note-off, panic, or device-mode SysEx. This can reduce USB/MIDI traffic and UI lag without changing musical semantics.

### 6. MIDI correctness and safety invariants

- Validate status/data-byte ranges before any output; validate SysEx manufacturer framing and 7-bit payload bytes.
- Keep pitch bend as a 14-bit quantity (0..16383), with centre 8192; do not reduce it to 7-bit CC resolution.
- Keep note identity per channel and note number; preserve overlapping same-pitch notes according to the host's supported semantics.
- Ensure every note-on has a corresponding note-off on mode change, stop, disconnect and shutdown; panic must be deterministic.
- Do not infer pad X/Y, MIDI 2.0 or MPE dimensions from aftertouch.
- Do not globally throttle input events; any rate limiting applies only to redundant visual output.

## Hardware validation matrix required before release

Test at least one original Push 1 on each supported OS/driver combination:

1. All 64 pads at velocities 1..127; verify note-off and no stuck notes.
2. Poly pressure and channel pressure modes, low/default/high hardware threshold; test simultaneous held pads and all eight live note views.
3. All 11 encoder touch sensors, clockwise/counter-clockwise detents, slow/fast turns and repeated equal deltas.
4. Touch strip at minimum, centre, maximum, continuous sweep, touch/release, and all supported modes; confirm 14-bit pitch-bend centre/endpoints and 24 LED feedback.
5. Every button, Shift combinations, RGB states, four LCD lines, brightness settings.
6. Both footswitch sockets with momentary and latching pedals where supported; verify press/release polarity and no duplicate sustain events.
7. USB unplug/replug, host restart, extension restart, mode switch while notes are held, and high-rate pad/LED activity.
8. Compare MIDI traces and visible device state with the virtual-device golden tests.

## Source references

- Ableton, original Push product announcement: https://downloads.ableton.com/press/l9_push_press_release.pdf
- Ableton, Push 1 manual: https://www.ableton.com/en/live-manual/12/using-push-1/
- Ableton, Push 1 aftertouch threshold: https://help.ableton.com/hc/en-us/articles/209072349-Push-1-2-Aftertouch
- Ableton, Push User Mode and MIDI mapping: https://help.ableton.com/hc/en-us/articles/209071249-Push-User-Mode-for-custom-MIDI-mappings
- Independent Push 1 teardown / construction notes: https://www.s-config.com/ableton-push-gen-1-breakage/
- Independent 2013 teardown overview: https://cdm.link/ableton-push-disassembled-by-czech-music-hackers-down-to-the-screw/

## Release position

The codebase already exposes most of the original Push 1's documented control surface. The highest-value remaining work is not to invent unsupported hardware features; it is to improve optional expression processing, output scheduling, reconnect/note-lifecycle safety, and physical-device verification. All algorithmic additions must be bypassable, default to the current behaviour, and pass the existing full virtual Push 1 suite on Linux and macOS before packaging.

## Visual rendering math and state replication refinement

The Push 1 LCD value-bar quantizer now uses exact integer arithmetic for the existing nearest-half-cell rule:

`round(16 × value / maximum) = floor((32 × value + maximum) / (2 × maximum))`

Inputs are bounded before multiplication, and 64-bit intermediates cover the full signed 32-bit input domain. The rendered 8-cell bar, half-cell tie rule, endpoint saturation, pan layout, glyphs and parameter semantics are unchanged. Exhaustive seven-bit tests plus integer-extreme cases compare against an independent integer oracle.

The visual MIDI adapter uses fixed-size state tables for the three existing pad LED channels and four LCD rows instead of boxed hash-map entries. A visual cache entry is committed only after the underlying MIDI output call returns successfully, so a failed send remains eligible for retry. Cache invalidation still forces a complete visual refresh. Pad note/channel selection, LED palette values, display SysEx frames, and all non-visual/musical messages remain unchanged and synchronous. No brightness curve, color remapping, animation, frame coalescing, or musical-message throttling was introduced. The adapter now uses independent per-pad and per-LCD-row locks: it preserves order for repeated updates to the same visual element, while a blocked LCD row cannot hold up a pad LED and a blocked pad LED cannot hold up an LCD row or another pad. Musical CC, aftertouch, pitch bend, program changes, non-LED notes and non-display SysEx do not acquire visual locks. The delegate/Bitwig MIDI transport remains responsible for its own physical port scheduling; this change removes adapter-level cross-class blocking, not the inherent serialization of a shared MIDI transport.

## DSP hot-path and numerical robustness refinement

The Push 1 expression engine now precomputes the complete 128-value pressure response table whenever the software threshold or curve changes. This preserves the same rounded, monotonic pressure mapping while removing exponentiation from each incoming aftertouch sample. The table is built off the event path and published as one completed array under the existing synchronized configuration boundary.

Per-note pressure filters and overlapping-note counters use fixed `[16][128]` tables, matching the finite MIDI channel/note address space. The eleven encoder clocks use fixed primitive arrays. This removes boxed integer/long keys, hash lookups, map growth and counter-wrap risk from the pressure/encoder hot paths; filter objects remain lazy and are created only when smoothing is enabled and a note receives pressure.

The One Euro filter retains the published speed-adaptive low-pass design (filtered derivative controls the dynamic cutoff). Its interpolation coefficient is evaluated as `dt / (dt + tau)`, and elapsed-time overflow is bounded rather than interpreted as a near-zero interval. Encoder acceleration has a direct exponent-one fast path and rejects overflowing elapsed intervals without inventing a speed burst. MIDI note edges remain unfiltered, default expression settings remain identity/bypass, and no new background thread or MIDI queue is introduced.

Regression coverage checks every pressure threshold (0..127), three curve exponents, monotonicity and the independent mathematical mapping; it also exercises extreme monotonic-clock values and overlapping same-pitch notes. This is algorithmic/virtual validation; physical pad-pressure noise, encoder cadence and perceived response still require a real Push 1.

Research references:
- Casiez, Roussel & Vogel, “1€ Filter: A Simple Speed-based Low-pass Filter for Noisy Input in Interactive Systems”, CHI 2012: https://doi.org/10.1145/2207676.2208639
- The MIDI Association, MIDI 1.0 / MIDI 2.0 specifications overview and compatibility notes: https://midi.org/specs
- Bitwig's public controller-extension source and developer-resource pointer: https://github.com/bitwig/bitwig-extensions

