# Push 1 scale-following contract

The selected Push 1 scale (scale type and root) governs every melodic or harmonic note-entry mode. The controller's explicit **Chromatic** option remains an intentional override in modes that already support it.

| Mode | Mapping source | Scale behavior |
|---|---|---|
| Play | `Scales.getNoteMatrix()` | Selected scale and root; Chromatic override supported |
| Piano | Upstream DrivenByMoss `PianoView` mapping | Deliberately unchanged; retains its original chromatic keyboard behavior |
| Chords | Active scale chord grid + `Scales.getChord()` | Chord roots and extensions are scale-degree based |
| Chords 2 | Chords scale matrix + `Scales.getChord()` | All enriched extensions and inversions are derived from the selected scale |
| Sequencer | `Scales.getSequencerMatrix()` | Melodic rows follow selected scale and root; Chromatic override supported |
| Poly Sequencer | `Scales.getNoteMatrix()` | Lower note-entry keyboard follows selected scale and root |
| Raindrops | `Scales.getSequencerMatrix()` | Note rows follow selected scale and root |

## Rhythmic exceptions

Drum, Drum 4, Drum 8 and Drum 64 use the dedicated drum-note matrix and drum offset. Their pad-to-drum-note mapping is deliberately independent of the musical scale. Session, mixer, transport and other utility views are not melodic note-entry modes.

## Piano exception

Piano is intentionally left exactly as DrivenByMoss provides it. Its conventional chromatic white/black-key layout is useful and is not modified by this scale-following work.

## Verification

Source-contract tests guard the mapping source for the melodic/harmonic modes and ensure drum modes continue using the dedicated drum matrix. Piano is excluded intentionally and remains upstream behavior.

Virtual verification does not replace testing on a physical Push 1 with Bitwig Studio 4.3.10.
