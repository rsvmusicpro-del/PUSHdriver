# Sequencer ownership and DrivenByMoss parity

Status: current architecture and behavior contract  
Target runtime: Push 1 / Bitwig 4.3.10 / Extension API 17 / Java 17  
Upstream: DrivenByMoss 19.2.2, pinned by `UPSTREAM.md`

## Ownership decision

The Classic Sequencer and Poly Sequencer do not need parallel project-owned engines.

- **Classic Sequencer:** PUSHdriver retains its `SequencerView` override and `ClassicSequencerEngine` for Push-specific page-follow, page-lock and loop-gesture policy. The existing DrivenByMoss note-sequencer base remains responsible for clip interaction.
- **Poly Sequencer:** use a narrowly scoped PUSHdriver `PolySequencerView` interaction overlay over the pinned DrivenByMoss `AbstractPolySequencerView`. The overlay owns persistent note selection, additive step insertion, chord inspection, individual note removal and merge-copy. There is no `PolySequencerEngine`, no Poly-specific raw-MIDI router and no patch to the upstream abstract view.

Both views edit the same selected Bitwig note clip through the inherited framework adapter. PUSHdriver must not introduce a second clip store, note cache, event state machine or note editor for Poly.

## Original DrivenByMoss Poly interaction

The Push grid is split into two areas:

- Lower four rows: 32 scale-aware playable note pads.
- Upper four rows: 32 sequencer step pads.

### Lower note area

The upstream `AbstractPolySequencerView.handleNoteArea` maps the incoming pad note through the active scale, updates pressed-key feedback, and stores the mapped pitch and velocity in `noteMemory` on note-on.

This memory is temporary, not a persistent user-managed selection. The upstream implementation clears it when a subsequent note event arrives more than 500 ms after the last memory reset. Note-off updates pressed-key feedback; it does not turn the note memory into a persistent SELECT-based set.

### Upper step area

The upstream handler processes the step on release:

1. It first gives the existing button-combination handlers a chance to act (Duplicate, Mute and note-length operations, plus the Push-specific Select/Shift handlers in the vendored concrete view).
2. If the aggregated step is already occupied, it clears the notes belonging to that step.
3. If the step is empty, it writes the notes currently in `noteMemory`, preserving their velocities unless Accent supplies the fixed accent value.
4. An empty note memory does not create a note; the view displays the upstream prompt to play notes in the lower area first.

An occupied-step tap is therefore a whole-step clear, not an additive insertion. A separate persistent pitch-selection workflow or inline per-note deletion editor is not part of this upstream interaction.

### Long press and combinations

- Long-pressing an upper step selects every note that starts at that step into the inherited edit-note list. This is the original entry point for editing the selected notes' duration.
- Select + upper step adds the notes at that step to the edit-note list.
- Shift + upper step changes the repeat setting for the notes at that step.
- Duplicate, Mute and note-length gestures remain handled by the inherited sequencer implementation.

The concrete vendored Push Poly view also retains its original Push-specific long-press coordinate mapping and Select/Shift step combinations. These are upstream behavior, not a new PUSHdriver editor.

## Why the project-specific Poly layer was removed

The former PUSHdriver Poly override duplicated both `handleNoteArea` and `handleSequencerArea`, then added persistent note selection, Select+lower-pad toggling, additive insertion into occupied steps, individual lower-pad note deletion, custom note-input suppression, raw MIDI event routing, and custom rendering/aggregation. Those changes replaced the upstream event semantics and coupled the view to additional mutable pad and editor state.

The restoration removes that parallel layer rather than trying to maintain two competing interpretations of the same physical pad events:

- the assembled extension now resolves Poly view behavior from the pinned vendor source;
- `PushControllerSetup` no longer intercepts raw MIDI for Poly;
- `prepare_push1.py` does not rewrite `AbstractPolySequencerView` observer or selected-step behavior; the project overlay handles the new gestures;
- no `PolySequencerEngine` exists; the view overlay reuses the upstream sequencer lifecycle and note observer.

The upstream Poly base registers its note observer once in its constructor. API 17 does not expose a matching observer-unregister method. Preserve that single upstream registration; do not add another observer or a project-specific routing layer.

## Regression contract

The virtual runtime regression checks the upstream user workflow:

1. The lower keyboard maps notes through the active scale and reports note-on/note-off feedback.
2. Notes played in sequence are captured in the upstream temporary note memory.
3. Tapping an empty upper step creates the captured chord.
4. Tapping the occupied step clears the complete chord.
5. Long-pressing that step selects all notes starting there for the inherited duration-edit workflow.

Static architecture checks ensure that:

- no PUSHdriver Poly view override exists;
- no PUSHdriver Poly engine exists;
- no Poly raw-MIDI interception exists in `PushControllerSetup`;
- the assembled framework retains the original `tb.addNoteObserver (this.keyManager::call)` registration;
- the Classic Sequencer's own engine and Push-specific behavior remain isolated.

## Change boundary

Changes to Poly musical behavior must first be justified against the pinned DrivenByMoss implementation and must not silently introduce a second event state machine. Any intentional UX change should be proposed separately, with explicit behavior requirements and tests, rather than bundled into a parity restoration.

A green virtual bench verifies the software path; real Bitwig 4.3.10 and Push 1 hardware are still required to qualify physical pad timing, note audition and recording.
