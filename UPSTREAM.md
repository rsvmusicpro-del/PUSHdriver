# Upstream source provenance

PUSHdriver assembles its Java source tree during the build from the upstream
DrivenByMoss 19.2.2 source revision:

- Repository: https://github.com/git-moss/DrivenByMoss
- Release: 19.2.2
- Immutable commit: `013620c1330cdcf896e96ef8fdc8a2123e4fce6a`
- License: LGPL-3.0 (see upstream source headers and repository license)

The complete upstream repository is now attached to this project as the `upstream/`
Git submodule, pinned to the immutable commit above. Clone with
`git clone --recurse-submodules` (or initialize submodules after cloning) to
retrieve all external source files and upstream build resources alongside this
project. GitHub Actions checks out submodules recursively, so builds no longer
need a separate checkout of a moving external reference.

The `scripts/prepare_push1.py` step gathers the shared framework, Bitwig adapter,
Push controller implementation, Maven metadata, local Maven repository and
required resources from `upstream/` into this project's build tree. It then
applies the Push 1-only adaptations, removes Push 2 display/HID and
unrelated controller implementations, and retains the upstream Raindrops view
for the Push 1 Note menu. The package verifier requires that view and its
registration to remain in the assembled extension. The package verifier checks that every assembled Java source
has a corresponding compiled class in `PUSHdriver.bwextension`, and that only
the Push 1 Bitwig extension entry point is registered.

Project-maintained Java overrides live under `overrides/java/` and are copied
into the generated source tree after the upstream selection. The Push 1 LCD SysEx framing is isolated in `Push1DisplayProtocol`, while
`Push1DisplayLayout` is the shared physical geometry contract: four LCD
modules side by side, each four rows by 17 characters, with eight logical
cells per row of alternating 9/8-character widths. `Push1DisplayGlyphs`
contains the eight reverse-engineered 5x8 programmable glyph bitmaps. The
production display and virtual hardware simulator share that geometry and
test every module, cell, character coordinate and custom glyph. Their
standalone Java regression tests run before the Maven build. See [the Push 1 hardware and protocol profile](docs/PUSH1-HARDWARE.md)
for the evidence and architecture boundaries used by this implementation.
