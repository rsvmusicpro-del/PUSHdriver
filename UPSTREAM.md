# DrivenByMoss source provenance

PUSHdriver builds from a controlled, minimal vendor snapshot of DrivenByMoss
19.2.2 at the immutable upstream commit
`013620c1330cdcf896e96ef8fdc8a2123e4fce6a`.

- Upstream repository: https://github.com/git-moss/DrivenByMoss
- Release: 19.2.2
- Source commit: `013620c1330cdcf896e96ef8fdc8a2123e4fce6a`
- License: GNU Lesser General Public License v3.0 (LGPL-3.0)
- Vendored location: `vendor/DrivenByMoss/`
- Integrity inventory: `vendor/DrivenByMoss/UPSTREAM-MANIFEST.json`
- Commit marker: `vendor/DrivenByMoss/UPSTREAM-COMMIT.txt`

## What is vendored

The snapshot contains the upstream runtime inputs consumed by
`scripts/prepare_push1.py`: the shared framework, Bitwig framework adapter,
Bitwig Push adapter, Push controller implementation, device and image
resources, DrivenByMoss manual, local dependency cache, and upstream LGPL
license text.

The Maven project descriptor (`pom.xml`) and Bitwig assembly descriptor
(`build/assembly/dep.xml`) are owned by PUSHdriver and live outside the
vendor snapshot. The build never copies a DrivenByMoss POM or assembly
descriptor into the project. This keeps product identity, packaging, build
plugins, and dependency selection under PUSHdriver control.

It is deliberately a build-input snapshot, not an unfiltered mirror of every
file in the upstream repository. The vendoring script
`scripts/vendor_drivenbymoss.py` checks the source checkout's Git commit
before copying, then writes a SHA-256 manifest for every included upstream
file. The assembly and source-ownership gates verify the pin, exact inventory,
and every digest before using the snapshot. An edited, missing, unexpected,
or incorrectly pinned upstream file fails closed.

## Local ownership and modifications

PUSHdriver-specific behavior remains in `overrides/java/` and the reviewed
assembly transformations in `scripts/prepare_push1.py` and
`scripts/push1_drum_track_state.py`. The Bitwig extension uses a stable,
PUSHdriver-owned UUID and product metadata, so it does not share the original
DrivenByMoss Push 1 extension identity. Those files are not silently folded
into the upstream snapshot. The upstream files remain attributable to their
original author and LGPL-3.0 terms; PUSHdriver modifications remain
identifiable in the project-owned layer.

The build copies the upstream LGPL license and the project's GPL-3.0 license
into the extension package and includes a NOTICE identifying the incorporated
DrivenByMoss source and its provenance.

## Independence boundary

PUSHdriver is operationally independent from the DrivenByMoss repository and
release process: it has no Git submodule, no upstream checkout during builds,
no Maven dependency on a DrivenByMoss artifact, its own Maven coordinates and
assembly descriptor, its own Bitwig extension UUID, and a hash-verified,
immutable source baseline. PUSHdriver can therefore be built and maintained
without following upstream branch or release changes.

It is not a clean-room reimplementation. Much of the controller and shared
framework implementation remains derived from the LGPL-3.0 DrivenByMoss source
snapshot. That code is deliberately retained to protect existing Push 1
behavior; attribution and applicable license obligations remain. The
independence claim is about product identity, build ownership, source control
and maintenance autonomy, not a claim that the inherited framework was
rewritten from scratch.

## Reproducing or refreshing the snapshot

The current project build does not need a Git submodule, a network checkout,
a moving upstream branch, or upstream build descriptors. It uses the
project-owned Maven and assembly files with the pinned runtime source snapshot. To reproduce the vendored snapshot from the
original pinned repository, check out the exact commit into `upstream/` and
run:

```bash
python3 scripts/vendor_drivenbymoss.py --source upstream --destination vendor/DrivenByMoss
python3 scripts/vendor_drivenbymoss.py --verify-only
```

A future upstream refresh is a separate reviewed migration: change the pin
only with an explicit compatibility audit, update the provenance and
manifest, review all assembly patch targets, and pass the full Linux and
Intel macOS quality gates. Never update the vendored source from a branch tip.
