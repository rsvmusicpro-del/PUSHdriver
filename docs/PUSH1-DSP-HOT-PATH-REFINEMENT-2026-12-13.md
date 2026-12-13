# Push 1 DSP hot-path refinement — 2026-12-13

## Scope

This change improves the concurrency architecture of the opt-in Push 1 signal-processing layer. It does not change the default MIDI mapping, velocity/pressure identity curves, Push 1 protocol, or Bitwig API 17 surface.

## Changes

- Pressure and note lifecycle operations are synchronized per MIDI channel (16 independent state domains), not on the DSP object monitor.
- Encoder acceleration state is synchronized per encoder (11 independent state domains).
- Velocity and pressure lookup tables are immutable after construction and safely published through volatile references. The MIDI read path is a bounded array lookup.
- Pressure filter and encoder acceleration settings are immutable snapshots. Configuration writers are serialized, but MIDI readers do not acquire the configuration object's monitor.
- Pressure filter instances carry a configuration generation. A profile change lazily reinitializes each note's filter on its next event rather than clearing all 2,048 note slots during the settings update.
- Reconnect resets acquire only the corresponding channel/encoder locks, preserving state consistency.

## Safety invariants

- MIDI data remains in the legal 7-bit range.
- Note-on overlap counts remain saturating and note-off only resets the filter when the final overlapping note is released.
- A pressure profile change cannot continue using a filter configured with stale coefficients.
- An encoder profile change invalidates its prior timing sample before acceleration is applied.
- Visual coalescing and critical MIDI FIFO semantics are unchanged.
- The algorithm deliberately uses lock sharding rather than claiming lock-free execution. It avoids unsafe lock-free mutation of per-note filter state and preserves deterministic per-channel/per-encoder ordering.

## Verification

The canonical GitHub Actions workflow runs the full virtual Push 1 quality gate on Linux and Intel macOS, including Java 17 compilation, protocol/runtime tests, fuzzed actions, feature/package audit, and extension packaging. The new concurrent stress test runs four independent channel/encoder workers while pressure and acceleration profiles are republished.

No numerical throughput multiplier is claimed here: the repository does not yet have a controlled physical Push 1/Bitwig 4.3.10 benchmark fixture. The change removes the object-wide serialization point and adds a reproducible concurrency regression test. A real hardware latency/CPU comparison remains a separate measurement step.

## Engineering references

- Bitwig controller integration and API resources: https://www.bitwig.com/support/technical_support/how-can-i-map-my-midi-controller-in-bitwig-studio-21/
- Bitwig MIDI controller guide: https://www.bitwig.com/userguide/latest/midi_controllers/
- Real-time MIDI queueing, bounded work, and note-off safety considerations: https://github.com/jebagu/realtime-audio-family-standards/blob/main/real_time_audio_architecture_master_standard.md
- Example of lock-free MIDI timing and explicit latency measurement: https://github.com/williamweston/jamrouter

The external references are design inspiration, not copied implementation. PUSHdriver retains its existing DrivenByMoss ownership boundaries and API 17 integration.
