# DrivenByMoss controlled vendor migration

## Decision and scope

PUSHdriver now carries a controlled snapshot of the exact DrivenByMoss 19.2.2
build inputs instead of relying on a Git submodule at build time. The upstream
source revision remains unchanged:
`013620c1330cdcf896e96ef8fdc8a2123e4fce6a`.

This is a source-delivery migration, not a framework rewrite. It does not
replace DrivenByMoss managers, Bitwig adapters, controller modes, MIDI
dispatch, note/clip models or musical semantics. PUSHdriver's existing
overrides and assembly-time adaptations remain separate and continue to be
applied by `scripts/prepare_push1.py`.

## Preservation contract

- The vendor script refuses any source checkout other than the exact pinned
  commit.
- Only upstream paths consumed by the existing assembly pipeline are copied.
- Every copied upstream file is recorded in a SHA-256 manifest.
- Both assembly and source-ownership validation fail closed on missing,
  unexpected, modified or incorrectly pinned vendor files.
- The upstream LGPL-3.0 license text is retained; the existing GPL-3.0 project
  license and packaged NOTICE remain present.
- The existing Push 1 feature contract, source ownership allowlists, assembly
  patches, virtual MIDI tests, fuzz tests, package checks and platform matrix
  remain required.
- The migration must not change MIDI identities, controller registrations,
  mode/view ownership, display protocol, musical calculations or user-visible
  behavior.

## Validation sequence

The migration branch's GitHub Actions workflow prepares the vendor snapshot
from the submodule pinned at the known commit, then runs the full virtual Push 1
quality gate and feature audit independently on Linux and Intel macOS. Only
after both platform jobs pass does it commit the vendor snapshot and remove
the Git submodule pointer and `.gitmodules`.

The normal build workflow then validates the committed, self-contained branch
through the standard pull-request checks. Passing CI establishes source
assembly, package and virtual-host behavior under the repository's API-17
simulator. It does not replace qualification in Bitwig Studio 4.3.10 with a
physical Push 1.

## Rollback

The migration is isolated on `agent/pushdriver-vendor-drivenbymoss`. The
original `custom` branch and its submodule remain untouched. If any parity,
licensing, assembly or platform check fails, do not remove the original
submodule from the base branch or merge the migration.
