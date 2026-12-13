# Chords 2 — harmonic voicings

Chords 2 keeps the existing Push 1 8×8 pad coordinates and the eight row families. Chords remains unchanged and continues to use the upstream DrivenByMoss chord intervals.

## Column behavior

| Physical columns | Inversion | Additional voicing |
|---|---|---|
| 1–4 | Root, first, second, third | Close-position voice leading |
| 5 | Root | Drop 2 |
| 6 | First | Drop 3 |
| 7 | Second | Drop 2 |
| 8 | Third | Drop 3 |

The inversion cycle is selected by column position. Voice leading is deterministic and calculated independently for each row: each voice is moved by the smallest available octave displacement toward the corresponding voice in the preceding column, while retaining ascending voice order. Drop spacing is applied after this octave optimization so it cannot be accidentally undone.

## Row families

Intervals below are **scale-degree offsets**, not semitone counts. The active Bitwig scale and key therefore continue to determine the actual pitches.

| Push row (bottom to top) | Chord family retained | Chords 2 scale-degree extensions |
|---|---|---|
| 1 | Triad | 3, 5, 7 |
| 2 | Power chord | 5, 8, 10 |
| 3 | Sus2 | 2, 5, 7 |
| 4 | Sus4 | 4, 5, 7 |
| 5 | Sixth | 3, 5, 6, 7 |
| 6 | Seventh | 3, 5, 7, 9 |
| 7 | Ninth | 3, 5, 7, 9, 11 |
| 8 | Eleventh | 3, 5, 7, 9, 11, 13 |

The added seventh, ninth, eleventh and thirteenth colors intentionally make Chords 2 harmonically distinct from Chords while retaining the same physical row meanings.

## MIDI and note lifetime

- The pad's mapped root remains octave-shifted using the existing MIDI-safe rule.
- Inversions may place chord tones above that root where the inversion or extension requires it.
- Every generated chord tone is constrained to MIDI note range 0–127.
- Chord pitches are retained per held physical pad. The matching note-off uses the exact pitches emitted by its note-on, even if the scale or octave changes while the pad is held.
- Delete behavior, track eligibility checks, physical pad bounds, and velocity validation remain unchanged.

## Verification boundary

The virtual runtime test exercises all eight columns and all eight rows, checks enriched note output, and checks matching note-off pitches. Linux and Intel macOS CI also assemble the production extension and run the repository's API 17 surface inventory and semantic feature audit. These checks do not replace a final test on a physical Push 1 with Bitwig Studio 4.3.10.
