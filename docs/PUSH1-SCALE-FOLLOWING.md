# Push 1 scale-following contract

The selected Push 1 scale (scale type and root) governs every melodic or harmonic note-entry mode. The controller's explicit **Chromatic** option remains an intentional override in modes that already support it.

| Mode | Mapping source | Scale behavior |
|---|---|---|
| Play | `Scales.getNoteMatrix()` | Selected scale and root; Chromatic override supported |
| Piano | `Scales.getPianoMatrix()` filtered by `getScaleIndex()` | Preserves the piano white/black-key geometry; out-of-scale keys are unmapped and shown off; Chromatic override restores all keys |
| Chords | Active scale chord grid + `Scales.getChord()` | Chord roots and extensions are scale-degree based |
| Chords 2 | Chords scale matrix + `Scales.getChord()` | All enriched extensions and inversions are derived from the selected scale |
| Sequencer | `Scales.getSequencerMatrix()` | Melodic rows follow selected scale and root; Chromatic override supported |
| Poly Sequencer | `Scales.getNoteMatrix()` | Lower note-entry keyboard follows selected scale and root |
| Raindrops | `Scales.getSequencerMatrix()` | Note rows follow selected scale and root |

## Rhythmic exceptions

Drum, Drum 4, Drum 8 and Drum 64 use the dedicated drum-note matrix and drum offset. Their pad-to-drum-note mapping is deliberately independent of the musical scale. Session, mixer, transport and other utility views are not melodic note-entry modes.

## Piano behavior

The piano layout remains a conventional chromatic-keyboard geometry. In a selected non-chromatic scale, physical keys whose MIDI pitch is not in the active scale are disabled (mapping `-1`) and their LEDs are turned off. This avoids silently substituting a different pitch or changing the keyboard's physical geometry. Turning on Chromatic explicitly restores the complete piano keyboard.

## Verification

The virtual runtime test checks D major and G minor pentatonic mappings across all 64 piano pads, verifies out-of-scale keys are disabled, and checks that the Chromatic override restores semitones. A source-contract test guards the mapping source for all melodic/harmonic modes and ensures drum modes continue using the drum matrix.

Virtual verification does not replace testing on a physical Push 1 with Bitwig Studio 4.3.10.
