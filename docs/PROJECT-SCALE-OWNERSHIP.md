# Push musical scale state ownership

The Push controller setup creates one shared `Scales` model for the active
extension/project context. Selecting another instrument or effect track must
not replace the project's selected musical scale.

The following values are project-wide and remain in that shared model:

- selected scale (for example Major or Minor);
- root-note / scale-offset index;
- scale layout;
- chromatic-mode selection and the layout-derived row mapping.

They are deliberately excluded from `PushTrackScaleState` snapshots. Track
selection must not restore an older scale/root/layout value from a track-local
snapshot or reset the project selection to the first track's defaults.

The following navigation values remain track-local in PUSHdriver:

- note-grid octave;
- piano-layout octave;
- drum-bank offset;
- drum-bank scroll increment.

Instrument and effect tracks use separate namespaces and global track
positions for those track-local values. This preserves existing per-track
navigation while keeping the musical scale itself consistent across tracks.

This contract concerns persistence across track and bank selection while the
controller's project context is active. It does not claim that the extension
serializes scale preferences into the Bitwig project file across application
restarts; that would be a separate document-settings feature and requires its
own API-17 lifecycle contract and tests.

The Java and Python regression suites enforce this ownership boundary.
