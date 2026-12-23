#!/usr/bin/env python3
"""Guard engine boundaries, lifecycle ownership and the single Push 1 pad map."""
from pathlib import Path
import re
import sys

ROOT = Path(__file__).resolve().parents[1]
OVERRIDES = ROOT / "overrides/java/de/mossgrabers/controller/ableton/push"
ENGINE_ROOT = OVERRIDES / "engine"
SEQUENCER_ROOT = ENGINE_ROOT / "sequencer"

FORBIDDEN_ENGINE_IMPORTS = (
    "de.mossgrabers.framework.",
    "de.mossgrabers.controller.ableton.push.controller.",
    "de.mossgrabers.controller.ableton.push.view.",
    "de.mossgrabers.controller.ableton.push.mode.",
    "javax.swing.",
    "java.awt.",
)
FORBIDDEN_ENGINE_APIS = (
    "getClip (", "getModel (", "getButton (", "getPadGrid (",
    "lightEx (", "sendMidi", "INoteClip", "IHwButton",
    "PushControlSurface", "ButtonID",
)


def main():
    errors = []
    grid = ENGINE_ROOT / "Push1PadGrid.java"
    base = SEQUENCER_ROOT / "AbstractSequencerEngine.java"
    classic = SEQUENCER_ROOT / "ClassicSequencerEngine.java"
    interface = SEQUENCER_ROOT / "SequencerEngine.java"
    classic_view = OVERRIDES / "view/SequencerView.java"
    poly_view = ROOT / "vendor/DrivenByMoss/src/main/java/de/mossgrabers/controller/ableton/push/view/PolySequencerView.java"
    poly_overlay = OVERRIDES / "view/PolySequencerView.java"

    required = (grid, base, classic, interface, classic_view, poly_view, poly_overlay)
    for path in required:
        if not path.is_file():
            errors.append(f"Required architecture source is missing: {path.relative_to(ROOT)}")
    if errors:
        return report(errors)

    engine_files = (grid, base, classic, interface)
    for path in engine_files:
        source = path.read_text(encoding="utf-8")
        for forbidden in FORBIDDEN_ENGINE_IMPORTS:
            if f"import {forbidden}" in source:
                errors.append(f"Engine imports framework/UI boundary {forbidden}: {path.relative_to(ROOT)}")
        for forbidden in FORBIDDEN_ENGINE_APIS:
            if forbidden in source:
                errors.append(f"Engine calls hardware/DAW API {forbidden.strip()}: {path.relative_to(ROOT)}")

    grid_source = grid.read_text(encoding="utf-8")
    for declaration in (
        r"FIRST_NOTE\s*=\s*36",
        r"PAD_COUNT\s*=\s*64",
        r"COLUMNS\s*=\s*8",
        r"ROWS\s*=\s*8",
    ):
        if not re.search(declaration, grid_source):
            errors.append(f"Push 1 grid contract missing declaration: {declaration}")

    classic_source = classic_view.read_text(encoding="utf-8")
    poly_source = poly_view.read_text(encoding="utf-8")
    if "Push1PadGrid.indexForNote (note)" not in classic_source:
        errors.append(f"View bypasses shared Push pad-note validation: {classic_view.relative_to(ROOT)}")
    if re.search(r"\bnote\s*-\s*36\b", classic_source):
        errors.append(f"View duplicates the Push pad MIDI offset: {classic_view.relative_to(ROOT)}")

    # Classic and Poly share the pinned DrivenByMoss sequencer abstractions.
    # The Poly overlay owns only Push 1 interaction policy; it must not fork the
    # framework, create a parallel engine or intercept the raw MIDI input path.
    if "extends AbstractNoteSequencerView<PushControlSurface, PushConfiguration>" not in classic_source:
        errors.append("Classic sequencer overlay must retain the upstream AbstractNoteSequencerView base.")
    if "extends AbstractPolySequencerView<PushControlSurface, PushConfiguration>" not in poly_source:
        errors.append("Vendored Poly Sequencer must retain the upstream AbstractPolySequencerView base.")
    poly_overlay_source = poly_overlay.read_text(encoding="utf-8")
    if "extends AbstractPolySequencerView<PushControlSurface, PushConfiguration>" not in poly_overlay_source:
        errors.append("Poly interaction overlay must extend the pinned AbstractPolySequencerView directly.")
    for contract in ("selectedPitches", "selectedVelocities", "inspectionStep",
                     "selectModifierPressed", "changeLengthOfNotes"):
        if contract not in poly_overlay_source:
            errors.append(f"Poly interaction overlay is missing its focused behavior: {contract}")
    if (SEQUENCER_ROOT / "PolySequencerEngine.java").exists():
        errors.append("Poly Sequencer must not have a PUSHdriver-owned feature engine.")
    if "onGridNoteLongPress" not in poly_source or "handleSequencerAreaButtonCombinations" not in poly_source:
        errors.append("Vendored Poly Sequencer's original Push note-edit and step-combination handlers are missing.")
    if "tb.addNoteObserver (this.keyManager::call);" not in (ROOT / "vendor/DrivenByMoss/src/main/java/de/mossgrabers/framework/view/sequencer/AbstractPolySequencerView.java").read_text(encoding="utf-8"):
        errors.append("Poly Sequencer must retain exactly the upstream KeyManager note observer.")
    if "setMidiCallback" in poly_overlay_source or "onRawMidiPadNote" in poly_overlay_source:
        errors.append("Poly interaction overlay must not intercept raw pad MIDI.");
    if "this.engine.activate ();" not in classic_source or "super.onActivate ();" not in classic_source:
        errors.append("Classic sequencer overlay must delegate activation and activate its local engine.")
    if "this.engine.deactivate ();" not in classic_source or "super.onDeactivate ();" not in classic_source:
        errors.append("Classic sequencer overlay must invalidate its local engine before delegating deactivation.")

    lifecycle = base.read_text(encoding="utf-8")
    for contract in ("Math.incrementExact (this.generation)", "this.onDeactivated ();",
                     "token.generation () == this.generation"):
        if contract not in lifecycle:
            errors.append(f"Engine lifecycle contract missing: {contract}")

    if "this.followPlayhead = true;" not in classic.read_text(encoding="utf-8"):
        errors.append("Classic engine must reset transient page-follow state on deactivation.")

    return report(errors)


def report(errors):
    if errors:
        for error in errors:
            print("ENGINE ARCHITECTURE ERROR: " + error, file=sys.stderr)
        return 1
    print("Engine architecture passed: Classic engine isolation and focused Poly interaction overlay over the pinned DrivenByMoss base.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
